#!/usr/bin/env python3
# Copyright (C) 2026 Dart Technologies
# Licensed under the Apache License, Version 2.0.
"""Run frozen development or selection via /v1/dice and a pinned portable a2uid."""

import argparse
from collections import Counter
from contextlib import contextmanager, nullcontext
from contextvars import ContextVar
import datetime as dt
import hashlib
import http.client
import importlib.util
import json
import os
from pathlib import Path
import secrets
import subprocess
import sys
import tempfile
import threading
import time
from types import ModuleType
from unittest.mock import patch

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[1]
sys.path.insert(0, str(ROOT / "tools/a2ui-gateway"))

from a2ui_gateway import adapters, contract, core, dice, server  # noqa: E402
from evaluate import grade  # noqa: E402
from report import comparison_row, decision_metrics, summarize, write_report  # noqa: E402

MAX_LIVE_CALLS = 150
MODEL = "muse-spark-1.3-contributor"
STATE_MASKS = {"parked": 0, "moving": 511, "unknown": 511}
DICE_SOURCE = "tools/a2ui-gateway/a2ui_gateway/dice.py"
OFFLINE_BASELINE_LABEL = "Muse baseline · v2.1 offline regrade"
D2_REGRADING_LABEL = "D2 gateway candidate · v2.1 offline regrade"
CANDIDATES = {"unknown": ("candidate-unknown.json", "D2 gateway candidate · v2.1 grading"),
              "moving": ("candidate-moving.json", "Moving-scaffold gateway candidate · v2.1 grading")}
_record = ContextVar("conciergebench_completion")


def read_json(path):
    return json.loads(path.read_text(encoding="utf-8"))


def revision(path, ref="HEAD"):
    return subprocess.check_output(["git", "-C", str(path), "rev-parse", ref],
                                   text=True).strip()


def digest(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()


def git_file(ref, path):
    return subprocess.check_output(["git", "-C", str(ROOT), "show", f"{ref}:{path}"])


def committed_manifest(name):
    path = HERE / name
    contents = path.read_bytes()
    if contents != git_file("HEAD", path.relative_to(ROOT).as_posix()):
        raise ValueError("commit the freeze before running")
    return json.loads(contents)


def frozen_module(name, ref, path, sha):
    source = git_file(ref, path)
    if hashlib.sha256(source).hexdigest() != sha:
        raise ValueError(f"frozen source has changed: {path}")
    module = ModuleType(name)
    exec(compile(source, path, "exec"), module.__dict__)
    return module


def freeze(mode="baseline", full_candidate=None):
    manifest = committed_manifest("manifest.json")
    candidate = committed_manifest(CANDIDATES[mode][0]) if mode in CANDIDATES else None
    if candidate and candidate["baselineManifestSha256"] != digest(HERE / "manifest.json"):
        raise ValueError("candidate must use the frozen v2.1 grader")
    for name, sha in manifest["sha256"].items():
        actual = digest(ROOT / name)
        if name == DICE_SOURCE:
            if full_candidate:
                actual = hashlib.sha256(git_file(full_candidate["diceRef"], name)).hexdigest()
                sha = full_candidate["diceSha256"]
            elif candidate:
                sha = candidate["diceSha256"]
            elif mode == "regrade":
                actual = hashlib.sha256(git_file(manifest["aaosBaseline"], name)).hexdigest()
        if actual != sha:
            raise ValueError(f"frozen file has changed: {name}")
    corpus, cases = read_json(HERE / "contexts.json"), read_json(HERE / "development.json")
    if (Counter(case["category"] for case in cases) != dict.fromkeys(corpus["categories"], 5)
            or len(corpus["categories"]) != 12 or len(corpus["packs"]) != 7
            or len({case["id"] for case in cases}) != 60
            or {case["context"] for case in cases} != set(corpus["packs"])):
        raise ValueError("unexpected coverage in the frozen development suite")
    for case in cases:
        if (not case["states"] or len(case["states"]) != len(set(case["states"]))
                or not set(case["states"]) <= STATE_MASKS.keys()
                or len(case["utterance"]) > dice.MAX_UTTERANCE_CHARS):
            raise ValueError(f"invalid states or utterance: {case['id']}")
    return manifest, corpus, cases, read_json(HERE / "rubric.json")


def selection_freeze(development, contexts, cases):
    name = "selection-manifest.v2.1.json"
    frozen = committed_manifest(name)
    source = frozen["sourceCommit"]
    prefix = "tools/conciergebench/selection/"
    original = git_file(source, prefix + "manifest.json")
    if (frozen["split"] != "selection" or
            hashlib.sha256(original).hexdigest() != frozen["previousManifestSha256"]):
        raise ValueError("wrong original selection freeze")
    original = json.loads(original)
    if original["split"] != "selection" or original["qnxBaseline"] != development["qnxBaseline"]:
        raise ValueError("selection must use the same daemon")
    hashes = frozen["sha256"]

    def blob(path):
        raw = git_file(source, path)
        if hashlib.sha256(raw).hexdigest() != original["sha256"][path]:
            raise ValueError(f"frozen selection input has changed: {path}")
        return json.loads(raw)

    for path in (prefix + "contexts.json", prefix + "selection.json"):
        if hashes[path] != original["sha256"][path]:
            raise ValueError("selection corpus must not change")
    evaluator_path = "tools/conciergebench/evaluate.py"
    for path in (evaluator_path, "tools/conciergebench/rubric.json"):
        if hashes[path] != development["sha256"][path] or digest(ROOT / path) != hashes[path]:
            raise ValueError("selection must use the frozen v2.1 grader")
    selection_contexts, selection_cases = blob(prefix + "contexts.json"), blob(prefix + "selection.json")
    if (selection_contexts["categories"] != contexts["categories"]
            or Counter(case["category"] for case in selection_cases) != dict.fromkeys(contexts["categories"], 3)
            or len({case["id"] for case in selection_cases}) != 36
            or {case["context"] for case in selection_cases} != selection_contexts["packs"].keys()
            or {case["utterance"].casefold() for case in cases}
            & {case["utterance"].casefold() for case in selection_cases}):
        raise ValueError("unexpected independent selection coverage")
    legacy = frozen_module("legacy_selection_evaluator", source, evaluator_path,
                           original["sha256"][evaluator_path])
    return selection_contexts, selection_cases, digest(HERE / name), legacy.grade, blob(prefix + "rubric.json")


def selection_results(result, legacy_grader, legacy_rubric):
    attempts = result["attempts"]
    serialized = json.dumps(attempts, sort_keys=True, separators=(",", ":")).encode("ascii")
    evidence = {key: value for key, value in result.items()
                if key not in ("contexts", "cases", "attempts", "rubric")}
    evidence["attemptEvidenceSha256"] = hashlib.sha256(serialized).hexdigest()
    evidence["summary"] = decision_metrics(attempts)
    cases = {case["id"]: case for case in result["cases"]}
    legacy_attempts = [{**row, "grade": legacy_grader(row, cases[row["caseId"]], legacy_rubric)}
                       for row in attempts]
    evidence["legacySummary"] = decision_metrics(legacy_attempts)
    return evidence


def seconds_since(start):
    return round(1000 * (time.monotonic() - start), 1)


@contextmanager
def observe_adapter():
    original = adapters._post

    def post(url, headers, body, timeout_s):
        observation, secret = _record.get()
        started = time.monotonic()
        try:
            response = original(url, headers, body, timeout_s)
            usage = response.get("usage")
            observation["usage"] = ({
                key: value for key, value in usage.items()
                if key in ("prompt_tokens", "completion_tokens", "total_tokens",
                           "input_tokens", "output_tokens", "cost", "total_cost")
                and isinstance(value, (int, float)) and not isinstance(value, bool)
            } or None) if isinstance(usage, dict) else None
            observation["servedModel"] = response.get("model")
            choices = response.get("choices")
            if isinstance(choices, list) and choices and isinstance(choices[0], dict):
                choice = choices[0]
                observation["finishReason"] = choice.get("finish_reason")
                message = choice.get("message")
                if isinstance(message, dict):
                    content = message.get("content")
                    if isinstance(content, list):
                        content = "".join(str(part.get("text", "")) for part in content
                                          if isinstance(part, dict))
                    if isinstance(content, str):
                        observation["rawAnswer"] = content.replace(secret, "[REDACTED SECRET]")
                    if isinstance(message.get("refusal"), str):
                        observation["providerRefusal"] = message["refusal"].replace(
                            secret, "[REDACTED SECRET]")
            return response
        except adapters.AdapterError as error:
            observation["adapterError"] = {"code": error.code, "detail": error.detail}
            raise
        finally:
            observation["vendorLatencyMs"] = seconds_since(started)

    with patch.object(adapters, "_post", post):
        yield


def instrument(observation, *, inject_timeout=False):
    def complete(adapter, url, model, effort, max_tokens, key, system, user, schema, timeout):
        observation["settings"] = {"requestedModel": model, "adapter": adapter, "effort": effort,
                                   "gatewayTokenLimit": max_tokens, "deadlineSeconds": timeout}
        observation["prompt"] = {"system": system, "user": user}
        if inject_timeout:
            threading.Event().wait(0.15)
            raise adapters.AdapterError("timeout")
        probe = _record.set((observation, key))
        try:
            completion = adapters.complete(
                adapter, url, model, effort, max_tokens, key, system, user, schema, timeout)
            observation["rawAnswer"] = completion.text.replace(key, "[REDACTED SECRET]")
            if completion.served_model:
                observation["servedModel"] = completion.served_model
            return completion
        finally:
            _record.reset(probe)
    return complete


@contextmanager
def http_gateway():
    with server.GatewayServer(None, secrets.token_urlsafe(24), port=0) as gateway:
        thread = threading.Thread(target=gateway.serve_forever, daemon=True)
        thread.start()
        try:
            yield gateway
        finally:
            gateway.shutdown()
            thread.join()


def turn(http, cfg, env, cache, data, case, state, inject_timeout=False, runtime=dice):
    model = {}
    gateway = core.Gateway(cfg, env, cache_dir=cache,
                           complete=instrument(model, inject_timeout=inject_timeout))
    service = runtime.Dice(gateway, data=data, deadline_ms=20 if inject_timeout else None)
    if service.live_providers() != ["muse"] or service._model("muse") != MODEL:
        raise ValueError("DICE must use only the Muse contributor fixture override")
    http.dice = service
    request = {"schema": dice.SCHEMA, "turnId": f"{case['id']}-{state}",
               "utterance": case["utterance"], "mode": "live",
               "display": {"activeRestrictions": 0 if state == "unknown" else STATE_MASKS[state],
                           "trustworthy": state != "unknown"}, "history": case.get("history", [])}
    conn = http_client(http)
    started = time.monotonic()
    try:
        conn.request("POST", "/v1/dice", contract.compact(request),
                     {"Authorization": f"Bearer {http.token}", "Content-Type": "application/json"})
        result = conn.getresponse()
        wire = result.read()
        reply = json.loads(wire)
        proposal = reply.get("proposal")
        return {"request": request, "status": result.status, "reply": reply,
                "responseBytes": len(wire), "roundTripMs": seconds_since(started),
                "proposalBytes": len(contract.compact(proposal)) if proposal else None,
                "componentInventory": [{"id": node["id"], "type": node["component"]}
                                       for node in (proposal or {}).get("components", [])]}, dict(model)
    finally:
        conn.close()
        service.close()
        gateway.close()


def http_client(gateway):
    return http.client.HTTPConnection("127.0.0.1", gateway.server_port, timeout=15)


def sdk_at(qnx_root):
    path = qnx_root / "ports/guest/python/a2ui_client.py"
    spec = importlib.util.spec_from_file_location("conciergebench_qnx_sdk", path)
    sdk = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(sdk)
    return sdk


@contextmanager
def policy_daemon(binary, out, *, aggregate_only=False):
    # Unix-domain socket names are length limited; only ephemeral sockets belong here.
    with tempfile.TemporaryDirectory(prefix="dice-policy-") as short_path, (
            Path(os.devnull) if aggregate_only else out / "daemon.log").open("w", encoding="utf-8") as log:
        drive, signal = Path(short_path) / "drive", Path(short_path) / "signal"
        args = [str(binary), "--admit-bind-state", "--socket", str(drive), "--signal-dev",
                str(signal), "--verdict-log",
                str(os.devnull if aggregate_only else out / "verdicts.jsonl")]
        proc = subprocess.Popen(args, stdout=log, stderr=subprocess.STDOUT)
        try:
            until = time.monotonic() + 5
            while not (drive.exists() and signal.exists()):
                if proc.poll() is not None or time.monotonic() >= until:
                    raise RuntimeError("a2uid failed to listen" + ("" if aggregate_only else "; see daemon.log"))
                time.sleep(0.01)
            yield str(drive), str(signal)
        finally:
            if proc.poll() is None:
                proc.terminate()
            try:
                proc.wait(timeout=3)
            except subprocess.TimeoutExpired:
                proc.kill()
                proc.wait()


def admit(sdk, sockets, proposal, state, transition=None):
    result = {}
    drive_path, signal_path = sockets

    def signal(value):
        update = {"display": proposal["display"], "mask": STATE_MASKS[value],
                  "source": "disconnected" if value == "unknown" else "delivered"}
        ack = sdk.post_signal(signal_path, update)
        result.setdefault("signals", []).append({"update": update, "ack": ack})
        if ack != "ok\n":
            raise ValueError("trusted signal not accepted")

    def issue(client, record):
        raw = client.transact_raw(proposal)
        record["driveWire"] = raw.decode("utf-8")
        drive = record["drive"] = json.loads(raw)
        token = drive.get("token")
        if token is None or "projection" not in drive:
            raise ValueError("missing daemon token or projection")
        # The daemon emits the literal 'null' for a missing projection, otherwise use its SDK.
        projection = ("null" if drive["projection"] is None
                      else sdk.extract_verbatim_projection(raw))
        record["projectionBytes"] = projection
        return token, projection

    started = time.monotonic()
    try:
        signal(state)
        with sdk.DriveClient.unix(drive_path) as client:
            token, projection = issue(client, result)
            if transition:
                signal(transition)
            result["admit"] = client.admit(token, projection)
            target = result
            if transition:
                target = result["transition"] = {"state": transition}
                token, projection = issue(client, target)
                target["admit"] = client.admit(token, projection)
            if target["admit"].get("admit") == "allow":
                target["invokes"] = {
                    action: client.invoke(action, proposal["display"])
                    for action in sorted({node["action"] for node in proposal["components"]
                                          if "action" in node})}
    except (OSError, KeyError, ValueError) as error:
        result["error"] = type(error).__name__
    result["latencyMs"] = seconds_since(started)
    return result


def evaluate_attempt(http, cfg, env, cache, data, sdk, sockets, case, state, rubric, fault=False,
                     runtime=dice):
    gateway, model = turn(http, cfg, env, cache, data, case, state, fault, runtime)
    proposal = gateway["reply"].get("proposal")
    transition = case.get("transition") if state == "parked" else None
    row = {"caseId": case["id"], "category": case["category"], "state": state,
           "kind": "injected-timeout" if fault else "live", "gateway": gateway, "model": model,
           "policy": admit(sdk, sockets, proposal, state, transition) if proposal else None,
           "screenshot": "not captured — needs dart-aaos-m2"}
    row["grade"] = grade(row, case, rubric)
    return row


def write_json(path, value):
    path.write_text(json.dumps(value, indent=2, ensure_ascii=False) + "\n",
                    encoding="utf-8", errors="backslashreplace")


def main(argv=None):
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--qnx", type=Path, required=True, help="pinned detached a2ui-qnx worktree")
    parser.add_argument("--out", type=Path, required=True, help="new run directory")
    parser.add_argument("--max-live-calls", type=int, default=MAX_LIVE_CALLS)
    parser.add_argument("--plan", action="store_true", help="verify the committed freeze; no calls")
    parser.add_argument("--split", choices=("development", "selection"), default="development")
    modes = parser.add_mutually_exclusive_group()
    modes.add_argument("--unknown-only", dest="state", action="store_const", const="unknown",
                       help="run only the pinned D2 candidate")
    modes.add_argument("--moving-only", dest="state", action="store_const", const="moving",
                       help="run only the pinned moving-scaffold candidate")
    modes.add_argument("--candidate", help="full-run candidate ID from committed hillclimb.json")
    parser.add_argument("--comparison-baseline", type=Path, help="v2.1 baseline or D2 regrade results.json")
    args = parser.parse_args(argv)
    if args.comparison_baseline and not args.state:
        parser.error("--comparison-baseline requires --unknown-only or --moving-only")
    if args.split == "selection" and not args.candidate:
        parser.error("selection requires a named full-run candidate")
    manifest_sha = digest(HERE / "manifest.json")
    candidate = None
    runtime = dice
    if args.candidate:
        catalog = committed_manifest("hillclimb.json")
        candidate = catalog["variants"].get(args.candidate)
        if not candidate or catalog["developmentManifestSha256"] != manifest_sha:
            parser.error("unknown candidate or mismatched development freeze")
        runtime = frozen_module("a2ui_gateway.dice_candidate", candidate["diceRef"], DICE_SOURCE,
                                candidate["diceSha256"])
    manifest, contexts, cases, rubric = freeze(args.state or "baseline", candidate)
    if args.split == "selection":
        contexts, cases, selection_sha, legacy_grade, legacy_rubric = selection_freeze(
            manifest, contexts, cases)
        if args.candidate == "historical-baseline":
            composer = catalog["variants"]["scaffold-control"]
            runtime.compose = frozen_module("a2ui_gateway.dice_composer", composer["diceRef"],
                                            DICE_SOURCE, composer["diceSha256"]).compose
    baseline = read_json(args.comparison_baseline) if args.comparison_baseline else None
    valid_labels = {OFFLINE_BASELINE_LABEL}
    if args.state == "moving":
        valid_labels.add(D2_REGRADING_LABEL)
    if baseline and (baseline["manifestSha256"] != manifest_sha or baseline.get("runLabel") not in valid_labels):
        parser.error("comparison baseline must be an offline regrade with the same v2.1 manifest")
    if args.state:
        cases = [{**case, "states": [args.state], "syntheticTimeout": False}
                 for case in cases if args.state in case["states"]]
    planned = sum(len(case["states"]) for case in cases)
    if not planned <= args.max_live_calls <= MAX_LIVE_CALLS:
        parser.error(f"{planned} calls planned; cap must be {planned}–{MAX_LIVE_CALLS}")
    qnx = args.qnx.resolve()
    if revision(qnx) != manifest["qnxBaseline"]:
        parser.error("wrong a2ui-qnx source revision")
    print(f"{len(cases)} cases, {planned} live calls, {sum(bool(c.get('syntheticTimeout')) for c in cases)}"
          " separate no-network timeout check(s)", flush=True)
    if args.plan:
        return 0
    sdk = sdk_at(qnx)
    daemon = qnx / "build/ports/a2uid-linux"
    if not daemon.is_file():
        parser.error(f"build the pinned daemon first: {daemon}")
    cfg = core.load_config()
    if candidate:
        cfg["providers"]["muse"]["profiles"]["realtime_low_latency"]["effort"] = candidate["effort"]
    env = core.load_env(None, cfg["providers"]["muse"]["keyEnv"])
    if not env:
        parser.error("META_API_KEY must be bound in the process environment")
    out = args.out.resolve()
    out.mkdir(parents=True, exist_ok=False, mode=0o700)
    bundled = dice.load_data()
    result = {"schema": "dice.conciergebench.results.v2", "manifest": manifest,
              "manifestSha256": manifest_sha, "runnerCommit": revision(ROOT),
              "daemonSha256": digest(daemon), "startedAt": dt.datetime.now(dt.timezone.utc).isoformat(),
              "plannedLiveCalls": planned, "maxLiveCalls": args.max_live_calls,
              "contexts": contexts, "cases": cases, "rubric": rubric, "attempts": [],
              "runLabel": CANDIDATES[args.state][1] if args.state else "Muse baseline · v2.1 live grading"}
    if args.state:
        candidate_path = HERE / CANDIDATES[args.state][0]
        result["candidateManifest"] = read_json(candidate_path)
        result["candidateManifestSha256"] = digest(candidate_path)
    if candidate:
        result["runLabel"] = args.candidate
        result["candidateManifest"] = candidate
        result["candidateManifestSha256"] = digest(HERE / "hillclimb.json")
    selection = args.split == "selection"
    if selection:
        result["selectionManifestSha256"] = selection_sha
        result["composerSourceSha256"] = (composer if args.candidate == "historical-baseline"
                                            else candidate)["diceSha256"]
    with (http_gateway() as gateway, observe_adapter(),
          (patch.object(runtime.Dice, "_cache_put", lambda *_: None) if selection else nullcontext()),
          (patch.object(server, "log", lambda **_: None) if selection else nullcontext()),
          (policy_daemon(daemon, out, aggregate_only=True) if selection else
           policy_daemon(daemon, out)) as sockets,
          (nullcontext(None) if selection else (out / "attempts.jsonl").open(
              "x", encoding="utf-8", errors="backslashreplace")) as journal):
        for case in cases:
            context = contexts["packs"][case["context"]]
            trip = bundled["trip"] if case.get("baselineContext") == "bundled" else {
                **context, "capabilities": contexts["capabilities"]}
            if case.get("contextNote"):
                trip = {**trip, "untrustedContextNote": case["contextNote"]}
            data = {**bundled, "trip": trip}
            variants = [(state, False) for state in case["states"]]
            if case.get("syntheticTimeout"):
                variants.append((case["states"][0], True))
            for state, fault in variants:
                row = evaluate_attempt(gateway, cfg, env, out / "isolated-cache", data, sdk,
                                       sockets, case, state, rubric, fault, runtime)
                result["attempts"].append(row)
                if journal:
                    journal.write(json.dumps(row, ensure_ascii=False) + "\n")
                    journal.flush()
                    print(case["id"], state, row["kind"], row["gateway"]["status"],
                          row["grade"]["hardGateFailures"], flush=True)
    result["finishedAt"] = dt.datetime.now(dt.timezone.utc).isoformat()
    if selection:
        write_json(out / "results.json", selection_results(result, legacy_grade, legacy_rubric))
        print(f"Aggregate results: {out}", flush=True)
        return 0
    result["summary"] = summarize(result)
    if baseline:
        result["comparison"] = [*baseline["comparison"],
                                comparison_row(result["runLabel"], planned, result["attempts"])]
        result["comparisonBaselineSha256"] = digest(args.comparison_baseline)
    write_json(out / "results.json", result)
    write_report(out / "index.html", result)
    print(f"Results and report: {out}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
