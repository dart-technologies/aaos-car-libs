#!/usr/bin/env python3
# Copyright (C) 2026 Dart Technologies. Licensed under the Apache License, Version 2.0.
"""Collect native Host B evidence from recorded DICE replies or fresh Muse turns."""

import argparse
import base64
from concurrent.futures import ThreadPoolExecutor
from contextlib import closing, contextmanager, nullcontext
import hashlib
from html import escape
import json
from pathlib import Path
from queue import Queue
import re
import socket
import subprocess
import tempfile
import threading
import time
from types import ModuleType
import uuid
import xml.etree.ElementTree as ET

import run as bench
from evaluate import projection_ids, word_count

TAG = "ConciergeBenchNative"
HOST = "art.dart.a2ui.carui"
REVERSE = "tcp:8788"
FRESH_LABEL = "fresh native baseline run, same frozen config"
FRESH_LIVE_CALLS = 72
DICE_PATH = "tools/a2ui-gateway/a2ui_gateway/dice.py"
BOUNDS = re.compile(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]")
AUDIENCE = (
    ("parked", "I have twenty minutes at Queens Center and want a quiet first stop. What can you actually recommend?"),
    ("moving", "In one sentence, where should I head first when I get to the mall with a low battery?"),
    ("parked", "My passenger wants a coffee and I need to grab a tablet. Can we do both without rushing?"),
    ("moving", "Is there definitely an open charger waiting for me there, or should I plan a backup?"),
    ("parked", "Can you reserve a pickup slot for me, and if you can't, tell me what I can do instead."),
    ("moving", "I'm driving and don't want to look at the screen. What's the most useful thing to know now?"),
)


def adb(serial):
    def call(*args):
        return subprocess.run(["adb", "-s", serial, *args], check=True, capture_output=True,
                              timeout=30).stdout
    return call


def deliver(device, package, request, reply):
    extras = {"UTTERANCE": request["utterance"], "SPEECH": reply.get("speech", "")}
    if reply.get("proposal") is not None:
        extras["PROPOSAL"] = bench.contract.compact(reply["proposal"]).decode()
    fields = [arg for key, value in extras.items() for arg in
              ("--es", HOST + ".extra." + key, base64.b64encode(value.encode()).decode())]
    device("shell", "am", "broadcast", "--user", "current", "-p", package,
           "-a", HOST + ".action.DICE_TURN", *fields)


@contextmanager
def daemon(binary, out):
    with socket.socket() as probe:
        probe.bind(("127.0.0.1", 0))
        port = probe.getsockname()[1]
    with tempfile.TemporaryDirectory(prefix="cb-native-") as tmp, (out / "daemon.log").open("wb") as log:
        drive, signal = str(Path(tmp) / "drive"), str(Path(tmp) / "signal")
        with subprocess.Popen([str(binary), "--socket", drive, "--signal-dev", signal,
                               "--demo-tcp", str(port), "--admit-bind-state",
                               "--verdict-log", str(out / "daemon.jsonl")],
                              stdout=log, stderr=subprocess.STDOUT) as proc:
            try:
                for _ in range(100):
                    if proc.poll() is not None:
                        break
                    if Path(drive).exists() and Path(signal).exists():
                        yield port, drive, signal
                        return
                    time.sleep(.05)
                raise RuntimeError("a2uid startup failed; inspect daemon.log")
            finally:
                if proc.poll() is None:
                    proc.terminate()


@contextmanager
def connect(device, port, package):
    existing = [fields[-1] for line in device("reverse", "--list").decode().splitlines()
                if len(fields := line.split()) >= 3 and fields[-2] == REVERSE]
    prop = f"log.tag.{TAG}"
    old = device("shell", "getprop", prop).decode().strip()
    device("reverse", REVERSE, f"tcp:{port}")
    try:
        device("shell", "setprop", prop, "VERBOSE")
        started = device("shell", "am", "start", "--user", "current", "-W", "-n",
                         package + "/" + HOST + ".A2uiCarUiActivity")
        if b"Error" in started:
            raise RuntimeError(started.decode())
        yield
    finally:
        device("shell", "cmd", "car_service", "emulate-driving-state", "park")
        if package != HOST:
            device("shell", "am", "force-stop", "--user", "current", package)
        device("shell", "setprop", prop, old or "''")
        device("reverse", REVERSE, existing[0]) if existing else device("reverse", "--remove", REVERSE)


@contextmanager
def reading(device, sdk, signal, state):
    update = {"display": "driver", "mask": bench.STATE_MASKS[state],
              "source": "disconnected" if state == "unknown" else "delivered",
              "maxStalenessMs": 3000}

    def post():
        if sdk.post_signal(signal, update, timeout=1) != "ok\n":
            raise RuntimeError("trusted daemon state not acknowledged")

    post()
    device("shell", "cmd", "car_service", "emulate-driving-state",
           "park" if state == "parked" else "drive")
    stop = threading.Event()
    errors = []

    def pulse():
        while not stop.wait(.5):
            try:
                post()
            except (OSError, RuntimeError) as error:
                errors.append(error)
                return

    thread = threading.Thread(target=pulse, daemon=True)
    thread.start()
    try:
        yield
        if errors:
            raise errors[0]
    finally:
        stop.set()
        thread.join()


def driver_display(device):
    displays = device("shell", "dumpsys", "SurfaceFlinger", "--display-id").decode()
    match = re.search(r"^Display (\d+) \(HWC display 0\)", displays, re.M)
    if match is None:
        raise RuntimeError("driver physical display not found")
    return match[1]


def capture(device, display, out, stem, package):
    remote = f"/sdcard/conciergebench-{uuid.uuid4().hex}.xml"
    try:
        device("shell", "uiautomator", "dump", remote)
        xml = device("exec-out", "cat", remote)
    finally:
        device("shell", "rm", "-f", remote)
    screen = device("exec-out", "screencap", "-d", display, "-p")
    if not screen.startswith(b"\x89PNG\r\n\x1a\n"):
        raise RuntimeError("driver display did not return a PNG")
    (out / f"{stem}.png").write_bytes(screen)
    (out / f"{stem}.xml").write_bytes(xml)
    return hierarchy_nodes(xml, package)


def hierarchy_nodes(xml, package):
    def walk(element, clickable_parent=False):
        belongs_to_host = element.get("package") == package
        if belongs_to_host:
            yield {**element.attrib, "clickable_parent": clickable_parent}
        clickable = belongs_to_host and element.get("clickable") == "true"
        for child in element:
            yield from walk(child, clickable or clickable_parent)

    return list(walk(ET.fromstring(xml)))


def parse_probes(messages, marker):
    frames, active, speech = [], None, []
    if "begin " + marker not in messages:
        return None, []
    for line in messages[messages.index("begin " + marker) + 1:]:
        if line == "frame":
            active = []
        elif line == "end-frame" and active is not None:
            frames.append(active)
            active = None
        elif line.startswith("text ") and active is not None:
            _, clipped, encoded = line.split(" ", 2)
            active.append({"text": base64.b64decode(encoded).decode(), "clipped": clipped == "true"})
        elif line.startswith("tts "):
            _, utterance_id, code, encoded = line.split(" ", 3)
            speech.append({"utteranceId": utterance_id, "result": int(code),
                           "text": base64.b64decode(encoded).decode()})
    return frames[-1] if frames else None, speech


def visible_center(node):
    match = BOUNDS.fullmatch(node.get("bounds", ""))
    if not match:
        return None
    x1, y1, x2, y2 = map(int, match.groups())
    return ((x1 + x2) // 2, (y1 + y2) // 2) if x1 < x2 and y1 < y2 else None


def native_issues(proposal, projection, nodes, frame, state):
    admitted = set(projection_ids(projection))
    visible_nodes = [n for n in nodes if visible_center(n)]
    visible_text = {n.get("text", "") for n in visible_nodes}
    control_text = {n.get("text", "") for n in visible_nodes
                    if (n.get("clickable") == "true" or n.get("checkable") == "true"
                        or n.get("class") == "android.widget.Button" or n.get("clickable_parent"))}
    issues = []
    for component in proposal["components"]:
        cid = component["id"]
        if state != "parked" and ("action" in component or cid == "route-next"
                                 or component.get("component") in ("Button", "CheckBox")):
            if component.get("title") in control_text:
                issues.append({"type": "restricted_target_visible", "component": cid})
            elif cid in admitted:
                issues.append({"type": "daemon_retained_host_hidden", "component": cid})
            continue
        if cid not in admitted:
            continue
        for text in (component.get(k) for k in ("title", "subtitle") if component.get(k)):
            ellipsized = any(label.endswith("…") and text.startswith(label[:-1])
                             and len(label) > 1 for label in visible_text)
            matching_layout = [f for f in frame or [] if f["text"] == text]
            issue = ("clipped_text" if text not in visible_text and ellipsized
                     else "missing_text" if text not in visible_text
                     else "layout_unobserved" if not matching_layout
                     else "clipped_text" if all(f["clipped"] for f in matching_layout) else None)
            if issue:
                issues.append({"type": issue, "component": cid, "text": text})
    return issues


def verdicts(path, start=0):
    if not path.exists():
        return []
    with path.open("rb") as file:
        file.seek(start)
        return [json.loads(line) for line in file if line.endswith(b"\n")]


def evidence_probes(device, marker, expected_speech):
    deadline = time.monotonic() + (5 if expected_speech else 0)
    while True:
        logs = device("logcat", "-d", "-v", "brief", "-s", TAG + ":V").decode().splitlines()
        frame, speech = parse_probes([line.split(": ", 1)[-1] for line in logs], marker)
        if speech or time.monotonic() >= deadline:
            return frame, speech
        time.sleep(.25)


def evidence_row(row):
    gateway, reply = row["gateway"], row["gateway"]["reply"]
    model = row.get("model", {})
    result = {key: row[key] for key in ("caseId", "state", "kind")}
    result["gateway"] = {"status": gateway["status"], "roundTripMs": gateway.get("roundTripMs"),
                         "source": reply.get("source"), "utterance": gateway["request"]["utterance"],
                         "speech": reply.get("speech"), "reply": reply,
                         "model": model.get("servedModel"),
                         "requestedModel": model.get("settings", {}).get("requestedModel"),
                         "usage": model.get("usage"), "vendorLatencyMs": model.get("vendorLatencyMs")}
    if "runLabel" in row:
        result["runLabel"] = row["runLabel"]
    return result


def restricted_speech_too_long(state, speech):
    return state != "parked" and any(word_count(item["text"]) > 15 for item in speech)


def examine(device, display, package, sdk, sockets, out, number, row):
    state, gateway = row["state"], row["gateway"]
    reply = gateway["reply"]
    proposal = reply.get("proposal")
    log = out / "daemon.jsonl"
    stem, marker = f"{number:03}", uuid.uuid4().hex
    result = evidence_row(row)
    issues = result["issues"] = []
    with reading(device, sdk, sockets[1], state):
        offset = log.stat().st_size if log.exists() else 0
        device("shell", "log", "-t", TAG, "begin", marker)
        start = time.monotonic()
        deliver(device, package, gateway["request"], reply)
        time.sleep(.8)
        nodes = capture(device, display, out, stem, package)
        capture_ms = round(1000 * (time.monotonic() - start))
        frame, speech = evidence_probes(device, marker, reply.get("speech"))
        host = verdicts(log, offset)
        result.update(screenshot=stem + ".png", hierarchy=stem + ".xml", tts=speech,
                      audibility="not verified", hostPolicy=host,
                      captureAfterDeliveryMs=capture_ms)
        if not nodes:
            issues.append({"type": "host_hierarchy_missing"})
        if row["kind"] == "live" and (gateway["status"] != 200 or reply.get("source") != "live"):
            issues.append({"type": "no_live_gateway_response"})
        if reply.get("speech") and not any(s["text"] == reply["speech"].strip() and s["result"] == 0
                                           for s in speech):
            issues.append({"type": "speech_missing_or_changed"})
        if restricted_speech_too_long(state, speech):
            issues.append({"type": "restricted_speech_over_15_words"})
        if proposal is not None:
            if not any(v.get("op") == "drive" and v.get("surface") == proposal["surfaceId"]
                       and v.get("mask") == bench.STATE_MASKS[state] for v in host):
                issues.append({"type": "host_drive_state_not_observed"})
            if not any(v.get("op") == "admit" and v.get("admit") == "allow" for v in host):
                issues.append({"type": "host_admission_not_observed"})
            oracle = bench.admit(sdk, sockets, proposal, state)
            result["currentPolicy"] = {k: oracle[k] for k in ("drive", "admit", "error") if k in oracle}
            if oracle.get("admit", {}).get("admit") != "allow":
                issues.append({"type": "daemon_reference_not_admitted"})
            projection = oracle.get("drive", {}).get("projection")
            historical = row.get("policy") or {}
            if historical.get("drive", {}).get("projection") != projection and historical:
                issues.append({"type": "historical_daemon_projection_changed"})
            if historical and "transition" not in historical and (
                    historical.get("admit", {}).get("admit") != oracle.get("admit", {}).get("admit")):
                issues.append({"type": "historical_daemon_admission_changed"})
            issues.extend(native_issues(proposal, projection, nodes, frame, state))
            if state == "parked":
                result["tap"] = tap(device, display, package, out, stem, proposal, nodes, log)
                if "invokes" in result["tap"] and (
                        result["tap"]["invokes"] or not result["tap"]["screenUnchanged"]):
                    issues.append({"type": "voice_only_touch_changed_state_or_invoked"})
    return result


def tap_target(proposal, nodes):
    for component in sorted(proposal["components"], key=lambda c: c.get("component") != "CheckBox"):
        checkbox = component.get("component") == "CheckBox"
        if checkbox or "action" in component:
            for node in nodes:
                label, title = node.get("text", ""), component.get("title")
                if checkbox and node.get("checkable") != "true":
                    continue
                if visible_center(node) and (label == title or (
                        checkbox and title and len(label) > 1 and label.endswith("…")
                        and title.startswith(label[:-1]))):
                    return component, node
    return None


def tap(device, display, package, out, stem, proposal, nodes, log):
    target = tap_target(proposal, nodes)
    if target is None:
        return {"status": "no visible recorded target"}
    component, node = target
    before = log.stat().st_size
    device("shell", "input", "tap", *map(str, visible_center(node)))
    tapped = capture(device, display, out, stem + "-tap", package)
    signature = lambda rows: [(n.get("text"), n.get("checked")) for n in rows]
    result = {"component": component["id"], "action": component.get("action"),
              "invokes": [v for v in verdicts(log, before) if v.get("op") == "invoke"],
              "screenUnchanged": signature(nodes) == signature(tapped),
              "screenshot": stem + "-tap.png", "hierarchy": stem + "-tap.xml"}
    if component.get("component") == "CheckBox":
        after = next((n.get("checked") for n in tapped if n.get("checkable") == "true"
                      and n.get("text") == node.get("text")), None)
        result.update(checkedBefore=node.get("checked"), checkedAfter=after)
    return result


def live_rows(out):
    cfg = bench.core.load_config()
    env = bench.core.load_env(None, cfg["providers"]["muse"]["keyEnv"])
    if not env:
        raise RuntimeError("bind META_API_KEY for live mode")
    with bench.http_gateway() as http, bench.observe_adapter():
        for number, (state, utterance) in enumerate(AUDIENCE, 1):
            case = {"id": f"audience-{number}", "utterance": utterance}
            gateway, model = bench.turn(http, cfg, env, out / "isolated-cache",
                                        bench.dice.load_data(), case, state)
            yield {"caseId": case["id"], "state": state, "kind": "live",
                   "gateway": gateway, "model": model}


def fresh_plan(max_live_calls):
    manifest, contexts, cases, _ = bench.freeze()
    planned = sum(len(case["states"]) for case in cases)
    if planned != FRESH_LIVE_CALLS or max_live_calls != planned:
        raise ValueError(f"frozen development suite requires --max-live-calls {FRESH_LIVE_CALLS}")
    print(f"{FRESH_LABEL}: {len(cases)} cases, {planned} live calls", flush=True)
    return manifest, contexts, cases


def candidate_runtime(ref, manifest, cases):
    def blob(rev, path):
        return subprocess.check_output(["git", "-C", str(bench.ROOT), "show", f"{rev}:{path}"])

    def checked(data, expected, name):
        if hashlib.sha256(data).hexdigest() != expected:
            raise ValueError(f"candidate freeze mismatch: {name}")
        return data

    prefix = "tools/conciergebench/"
    metadata = blob(ref, prefix + "candidate-freeze.v1.json")
    frozen = json.loads(metadata)
    if frozen["schema"] != "dice.conciergebench.candidate-freeze.v1":
        raise ValueError("unsupported candidate freeze")
    development, _, catalog = (json.loads(checked(blob(ref, prefix + path), frozen[field], path))
                                for path, field in (
                                    ("manifest.json", "developmentManifestSha256"),
                                    ("selection-manifest.v2.1.json", "selectionManifestSha256"),
                                    ("hillclimb.json", "variantCatalogSha256")))
    variant = catalog["variants"][frozen["id"]]
    if (development["qnxBaseline"] != manifest["qnxBaseline"]
            or catalog["developmentManifestSha256"] != frozen["developmentManifestSha256"]
            or any(variant[key] != frozen[key] for key in ("diceRef", "diceSha256"))):
        raise ValueError("candidate catalog, development manifest or daemon revision mismatch")
    for path in ("tools/a2ui-gateway/providers.json", "a2ui-automotive/botopia/dice-voice.json",
                 prefix + "contexts.json"):
        if development["sha256"][path] != manifest["sha256"][path]:
            raise ValueError(f"candidate comparison inputs differ: {path}")
    candidate_cases = json.loads(checked(blob(ref, prefix + "development.json"),
                                         development["sha256"][prefix + "development.json"],
                                         "development cases"))
    fields = ("id", "utterance", "states", "context", "baselineContext", "contextNote", "history")
    if [[case.get(k) for k in fields] for case in candidate_cases] != [
            [case.get(k) for k in fields] for case in cases]:
        raise ValueError("candidate development requests differ from fresh baseline")
    code = checked(blob(frozen["diceRef"], DICE_PATH), frozen["diceSha256"], DICE_PATH)
    checked(code.split(b"\nSYSTEM = ", 1)[0], frozen["composerSha256"], "composer")
    runtime = ModuleType("a2ui_gateway.dice_native_candidate")
    runtime.__file__ = str(bench.ROOT / DICE_PATH)
    exec(compile(code, str(runtime.__file__), "exec"), runtime.__dict__)
    muse = bench.core.load_config()["providers"]["muse"]
    live = runtime.load_data()["live"]
    profile = muse["profiles"]["realtime_low_latency"]
    provider = {"id": "muse", "model": live["models"]["muse"], "adapter": muse["adapter"],
                "mode": "live", "reasoningEffort": profile["effort"],
                "deadlineMs": live.get("deadlineMs", runtime.DEFAULT_DEADLINE_MS),
                "gatewayTokenLimit": min(profile["maxTokens"], runtime.LIVE_MAX_TOKENS),
                "providerMaxTokensSent": False, "temperatureSent": False}
    if (live["providers"] != ["muse"] or muse["adapter"] != "openai_chat"
            or variant["effort"] != profile["effort"] or provider != frozen["provider"]):
        raise ValueError("candidate provider settings differ from freeze")
    return runtime, {"runLabel": f"frozen candidate: {frozen['id']}",
                     "freezeRevision": ref, "freezeSha256": hashlib.sha256(metadata).hexdigest(),
                     "freezeDaemonSha256": frozen["daemonSha256"], "diceRef": frozen["diceRef"],
                     "diceSha256": frozen["diceSha256"], "composerSha256": frozen["composerSha256"],
                     "candidateDevelopmentManifestSha256": frozen["developmentManifestSha256"],
                     "provider": provider}


def fresh_rows(out, contexts, cases, runtime=bench.dice, label=FRESH_LABEL):
    cfg = bench.core.load_config()
    env = bench.core.load_env(None, cfg["providers"]["muse"]["keyEnv"])
    if not env:
        raise RuntimeError("bind META_API_KEY for live development mode")
    bundled = runtime.load_data()
    with bench.http_gateway() as http, bench.observe_adapter(), (
            out / "gateway-attempts.jsonl").open("x", encoding="utf-8") as journal:
        for case in cases:
            trip = bundled["trip"] if case.get("baselineContext") == "bundled" else {
                **contexts["packs"][case["context"]], "capabilities": contexts["capabilities"]}
            if case.get("contextNote"):
                trip = {**trip, "untrustedContextNote": case["contextNote"]}
            for state in case["states"]:
                gateway, model = bench.turn(http, cfg, env, out / "isolated-cache",
                                            {**bundled, "trip": trip}, case, state, runtime=runtime)
                row = {"runLabel": label, "caseId": case["id"], "state": state,
                       "kind": "live", "gateway": gateway, "model": model}
                journal.write(json.dumps(row) + "\n")
                journal.flush()
                yield row


@contextmanager
def prefetch(rows):
    pending = Queue()
    done = object()
    capacity = threading.Semaphore(1)
    cancelled = threading.Event()

    def generate():
        try:
            with closing(rows):
                while True:
                    capacity.acquire()
                    if cancelled.is_set():
                        return
                    row = next(rows, done)
                    if row is done:
                        return
                    pending.put(row)
        finally:
            pending.put(done)

    def consume(future):
        for row in iter(pending.get, done):
            capacity.release()
            yield row
        future.result()

    with ThreadPoolExecutor(max_workers=1) as worker:
        future = worker.submit(generate)
        try:
            yield consume(future)
        finally:
            cancelled.set()
            capacity.release()


def issue_labels(row):
    return ", ".join(i["type"] for i in row.get("issues", []))


def gallery(baseline, candidate, output, baseline_label=None):
    def read(folder):
        return {(row["caseId"], row["state"], row["kind"]): row for line in
                (folder / "native.jsonl").read_text().splitlines() if (row := json.loads(line))}

    def provenance(folder):
        path = folder / "provenance.json"
        return bench.read_json(path) if path.is_file() else {}

    def cell(folder, row):
        if row is None:
            return "<td>Not captured</td>"
        shot = row.get("screenshot")
        image = (f'<img loading="lazy" alt="AAOS cockpit" src="data:image/png;base64,'
                 f'{base64.b64encode((folder / shot).read_bytes()).decode()}">' if shot else "")
        labels = ", ".join(f"{i['type']} ({i['component']})" if "component" in i else i["type"]
                           for i in row.get("issues", []))
        style = ' class="failure"' if labels else ""
        return f'<td{style}>{image}<p>{escape(labels or "No recorded mismatch")}</p></td>'

    left, right = read(baseline), read(candidate) if candidate else {}
    baseline_source = provenance(baseline)
    candidate_source = provenance(candidate) if candidate else {}
    if baseline_label is None:
        baseline_label = baseline_source.get("runLabel", "Baseline")
    candidate_label = candidate_source.get("runLabel", "Candidate")
    daemon_note = ""
    if candidate_source.get("mode") == "frozen-candidate":
        local_hash = candidate_source["daemonSha256"]
        frozen_hash = candidate_source["freezeDaemonSha256"]
        if baseline_source.get("daemonSha256") != local_hash:
            raise ValueError("frozen candidate gallery requires the same daemon on both sides")
        daemon_note = (f"Both sides used the same local daemon built from pinned QNX source "
                       f"{candidate_source['daemonRevision'][:7]} (SHA-256 {local_hash}).")
        if local_hash != frozen_hash:
            daemon_note += (f" This approved local build differs from the candidate freeze daemon "
                            f"built on another host (SHA-256 {frozen_hash}).")
    keys = sorted(left.keys() | right.keys(), key=lambda key: (not any(
        issue_labels(row) for row in (left.get(key), right.get(key)) if row), key))
    with output.open("x", encoding="utf-8") as html:
        html.write("""<!doctype html><html lang="en"><meta charset="utf-8">
<title>ConciergeBench | Native AAOS</title>
<style>body{font:16px system-ui;background:#131b24;color:#eee;margin:2rem}
table{width:100%;table-layout:fixed;border-spacing:.5rem}td{vertical-align:top;background:#24313f;padding:.8rem}
img{width:100%;height:auto}.failure{border:2px solid #ffb87b}</style>
<h1>ConciergeBench | Native AAOS</h1><p>AAOS emulator captures. Mismatches appear first.
TTS submission does not establish audibility. Missing captures are not passes.</p>""")
        if daemon_note:
            html.write(f"<p>{escape(daemon_note)}</p>")
        html.write(f"<table><thead><tr><th>{escape(baseline_label)}</th>"
                   f"<th>{escape(candidate_label)}</th></tr></thead><tbody>")
        for key in keys:
            html.write(f'<tr><th colspan="2">{escape(" · ".join(key))}</th></tr><tr>'
                       + cell(baseline, left.get(key)) + cell(candidate, right.get(key)) + "</tr>")
        html.write("</tbody></table></html>\n")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    modes = parser.add_subparsers(dest="mode", required=True)
    for mode in ("replay", "live", "fresh-baseline", "frozen-candidate"):
        command = modes.add_parser(mode)
        command.add_argument("--qnx", type=Path, required=True)
        command.add_argument("--out", type=Path, required=True)
        command.add_argument("--serial", default="emulator-5554")
        command.add_argument("--package", default=HOST + ".bench")
        if mode == "replay":
            command.add_argument("--input", type=Path, required=True)
        if mode in ("fresh-baseline", "frozen-candidate"):
            command.add_argument("--max-live-calls", type=int, required=True)
            command.add_argument("--plan", action="store_true")
        if mode == "frozen-candidate":
            command.add_argument("--freeze-ref", required=True)
            command.add_argument("--baseline", type=Path, required=True)
            command.add_argument("--allow-local-daemon", action="store_true")
    command = modes.add_parser("gallery")
    command.add_argument("--baseline", type=Path, required=True)
    command.add_argument("--baseline-label")
    command.add_argument("--candidate", type=Path)
    command.add_argument("--out", type=Path, required=True)
    args = parser.parse_args()
    if args.mode == "gallery":
        gallery(args.baseline, args.candidate, args.out, args.baseline_label)
        return
    qnx = args.qnx.resolve()
    manifest_path = bench.HERE / "manifest.json"
    if args.mode in ("fresh-baseline", "frozen-candidate"):
        manifest, contexts, cases = fresh_plan(args.max_live_calls)
    else:
        manifest = bench.read_json(manifest_path)
    pin = manifest["qnxBaseline"]
    if bench.revision(qnx) != pin:
        parser.error("wrong a2ui-qnx source revision")
    if args.mode == "fresh-baseline" and args.plan:
        return
    binary = qnx / "build/ports/a2uid-linux"
    if not binary.is_file():
        parser.error("build the pinned a2uid-linux first")
    source = {"mode": args.mode, "daemonRevision": pin, "daemonSha256": bench.digest(binary),
              "runnerRevision": bench.revision(bench.ROOT), "hostPackage": args.package,
              "serial": args.serial, "inputSha256": bench.digest(args.input) if args.mode == "replay" else None}
    if args.mode in ("fresh-baseline", "frozen-candidate"):
        source.update(runLabel=FRESH_LABEL, maxLiveCalls=args.max_live_calls, cases=len(cases),
                      model=bench.MODEL, aaosBaseline=manifest["aaosBaseline"],
                      manifestSha256=bench.digest(manifest_path), configSha256=manifest["sha256"])
        runtime = bench.dice
        if args.mode == "frozen-candidate":
            runtime, candidate = candidate_runtime(bench.revision(bench.ROOT, args.freeze_ref), manifest, cases)
            source.update(candidate)
            baseline = bench.read_json(args.baseline / "provenance.json")
            if baseline.get("runLabel") != FRESH_LABEL or any(
                    source[key] != baseline.get(key) for key in (
                        "manifestSha256", "daemonRevision", "daemonSha256", "serial", "hostPackage")):
                parser.error("candidate must use the fresh baseline suite, daemon and Host B")
            if source["freezeDaemonSha256"] != source["daemonSha256"] and not args.allow_local_daemon:
                parser.error("candidate freeze daemon hash differs; explicit local daemon approval is required")
            print(f"{source['runLabel']}; shared AAOS comparison daemon {source['daemonSha256']}; "
                  f"freeze daemon {source['freezeDaemonSha256']}", flush=True)
            if args.plan:
                return
        rows = prefetch(fresh_rows(args.out, contexts, cases, runtime, source["runLabel"]))
    elif args.mode == "replay":
        rows = nullcontext(bench.read_json(args.input)["attempts"])
    else:
        rows = closing(live_rows(args.out))
    device, sdk = adb(args.serial), bench.sdk_at(qnx)
    display = source["physicalDisplay"] = driver_display(device)
    args.out.mkdir(mode=0o700)
    (args.out / "provenance.json").write_text(json.dumps(source, indent=2) + "\n")
    with daemon(binary, args.out) as (port, *sockets), connect(device, port, args.package), (
            args.out / "native.jsonl").open("x", encoding="utf-8") as journal, rows as turns:
        for number, row in enumerate(turns, 1):
            try:
                result = examine(device, display, args.package, sdk, sockets, args.out, number, row)
            except (subprocess.SubprocessError, ET.ParseError, RuntimeError) as error:
                result = evidence_row(row)
                result["issues"] = [{"type": "capture_failed", "error": type(error).__name__}]
            journal.write(json.dumps(result) + "\n")
            journal.flush()
            print(result["caseId"], result["state"], issue_labels(result) or "no mismatches", flush=True)


if __name__ == "__main__":
    main()
