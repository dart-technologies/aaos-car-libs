#!/usr/bin/env python3
# Copyright (C) 2026 Dart Technologies
#
# Licensed under the Apache License, Version 2.0 (the "License");
# you may not use this file except in compliance with the License.
# You may obtain a copy of the License at
#
#      http://www.apache.org/licenses/LICENSE-2.0
#
# Unless required by applicable law or agreed to in writing, software
# distributed under the License is distributed on an "AS IS" BASIS,
# WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
# See the License for the specific language governing permissions and
# limitations under the License.
"""Reproducible BOTOPIA integrated transaction verifier (Host B <-> a2uid-linux).

Runs the live policy daemon (`a2uid-linux --demo-tcp 8788 --admit-bind-state`)
and the operator-side safety-signal simulator (`safety_signal_sim.py --aaos-uxr`)
against Host B on a connected AAOS emulator, asserting both the rendered UI and
the daemon's JSONL verdict log across:
  1. untrusted startup (no signal delivered -> mask 511, option pruned, apply REFUSE)
  2. park (mask 0, option + apply rendered; CheckBox toggle + Apply->Confirm invoke)
  3. drive while confirmation dialog is open (dialog dismissed, option pruned, apply REFUSE)
  4. repark (option + apply restored)
  5. heartbeat silence (daemon staleness -> mask 511 while AAOS local UXR stays parked)
  6. service loss (daemon terminated -> "Policy service unavailable", no demo fallback)
  7. recovery (daemon restarted + park signal -> parked rows restored)

Exit codes: 0 pass, 1 assertion failure, 2 prerequisites missing.
"""
import argparse
import json
import os
import re
import shutil
import socket
import subprocess
import sys
import tempfile
import time
import xml.etree.ElementTree as ET


ACTIVITY = "art.dart.a2ui.carui/.A2uiCarUiActivity"
PACKAGE = "art.dart.a2ui.carui"
EXTRA_WINTER = "art.dart.a2ui.carui.extra.WINTER_COMMUTE"
EXTRA_DICE = "art.dart.a2ui.carui.extra.DICE_ERRAND"
HOST_B_PORT = 8788


class CheckFailure(AssertionError):
    pass


def run_adb(serial, *args, check=True):
    cmd = ["adb"]
    if serial:
        cmd += ["-s", serial]
    cmd += list(args)
    return subprocess.run(cmd, capture_output=True, text=True, check=check)


def driver_display_id(serial):
    out = run_adb(serial, "shell", "dumpsys", "SurfaceFlinger", "--display-id").stdout
    match = re.search(r"^Display\s+(\d+)", out, re.M)
    return match.group(1) if match else None


def capture_screenshot(serial, display_id, path):
    cmd = ["adb"]
    if serial:
        cmd += ["-s", serial]
    cmd += ["exec-out", "screencap"]
    if display_id:
        cmd += ["-d", display_id]
    cmd += ["-p"]
    data = subprocess.run(cmd, capture_output=True, check=True).stdout
    with open(path, "wb") as handle:
        handle.write(data)


def dump_ui_nodes(serial):
    run_adb(serial, "shell", "uiautomator", "dump", "/sdcard/botopia-ui.xml")
    xml_text = run_adb(serial, "shell", "cat", "/sdcard/botopia-ui.xml").stdout
    root = ET.fromstring(xml_text)
    nodes = []
    for node in root.iter("node"):
        text = node.attrib.get("text", "")
        if text:
            nodes.append({
                "text": text,
                "enabled": node.attrib.get("enabled") == "true",
                "checked": node.attrib.get("checked") == "true",
                "bounds": node.attrib.get("bounds", ""),
                "class": node.attrib.get("class", ""),
            })
    return nodes


def find_node(nodes, text, class_substr=None):
    for node in nodes:
        if node["text"] == text and (class_substr is None or class_substr in node["class"]):
            return node
    return None


def bounds_center(bounds):
    match = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", bounds)
    if not match:
        raise CheckFailure(f"unparseable bounds: {bounds!r}")
    x1, y1, x2, y2 = map(int, match.groups())
    return (x1 + x2) // 2, (y1 + y2) // 2


def wait_for_daemon(sig_path, port, timeout_s=5.0):
    deadline = time.monotonic() + timeout_s
    while time.monotonic() < deadline:
        if os.path.exists(sig_path):
            try:
                sock = socket.create_connection(("127.0.0.1", port), timeout=0.5)
                sock.close()
                return
            except OSError:
                pass
        time.sleep(0.05)
    raise CheckFailure(f"a2uid-linux did not listen on 127.0.0.1:{port}")


def start_daemon(a2uid, sock_path, sig_path, verdict_path, port):
    for path in (sock_path, sig_path):
        if os.path.exists(path):
            os.unlink(path)
    proc = subprocess.Popen(
        [
            a2uid,
            "--socket", sock_path,
            "--signal-dev", sig_path,
            "--verdict-log", verdict_path,
            "--demo-tcp", str(port),
            "--admit-bind-state",
        ],
        stdout=subprocess.PIPE,
        stderr=subprocess.PIPE,
        text=True,
    )
    wait_for_daemon(sig_path, port)
    return proc


def read_verdicts_since(verdict_path, start_line):
    if not os.path.exists(verdict_path):
        return [], start_line
    with open(verdict_path, encoding="utf-8") as handle:
        lines = handle.read().splitlines()
    return [json.loads(line) for line in lines[start_line:]], len(lines)


def assert_ui_state(nodes, *, summary, option, apply_enabled, unavailable):
    has_summary = find_node(nodes, "Winter commute") is not None
    has_option = find_node(nodes, "Preheat cabin") is not None
    apply_node = find_node(nodes, "Apply")
    has_unavailable = find_node(nodes, "Policy service unavailable") is not None

    if has_summary != summary:
        raise CheckFailure(f"expected summary={summary}, got {has_summary}")
    if has_option != option:
        raise CheckFailure(f"expected option={option}, got {has_option}")
    if apply_enabled is None:
        if apply_node is not None:
            raise CheckFailure("expected Apply row absent, but found it")
    else:
        if apply_node is None:
            raise CheckFailure("expected Apply row present, but missing")
        if apply_node["enabled"] != apply_enabled:
            raise CheckFailure(
                f"expected Apply enabled={apply_enabled}, got {apply_node['enabled']}"
            )
    if has_unavailable != unavailable:
        raise CheckFailure(f"expected unavailable={unavailable}, got {has_unavailable}")


def assert_has_verdict(verdicts, *, op, **fields):
    for entry in verdicts:
        if entry.get("op") != op:
            continue
        if all(entry.get(k) == v for k, v in fields.items()):
            return entry
    raise CheckFailure(f"missing verdict op={op!r} fields={fields!r} in {verdicts[-4:]!r}")


def dice_arc(serial, display, output, verdict_path, advance, daemon, record):
    def wait_for_rows(*titles):
        deadline = time.monotonic() + 12
        while True:
            nodes = dump_ui_nodes(serial)
            if all(find_node(nodes, title) for title in titles):
                return nodes
            if time.monotonic() >= deadline:
                raise CheckFailure(f"expected DICE rows {titles}, got {nodes}")

    def tap_node(nodes, title, class_substr=None):
        node = find_node(nodes, title, class_substr)
        if not node or not node["enabled"]:
            raise CheckFailure(f"DICE control {title!r} is not available")
        x, y = bounds_center(node["bounds"])
        run_adb(serial, "shell", "input", "tap", str(x), str(y))

    def save_store(store):
        tap_node(wait_for_rows(store), store)
        nodes = wait_for_rows("Save list")
        _, position = read_verdicts_since(verdict_path, 0)
        tap_node(nodes, "Save list")
        nodes = wait_for_rows("Save list?", "Confirm")
        verdicts, _ = read_verdicts_since(verdict_path, position)
        assert_has_verdict(verdicts, op="invoke", action="diceSaveList", mask=0,
                           source="delivered", decision="CONFIRM")
        tap_node(nodes, "Confirm", "Button")
        nodes = wait_for_rows("List saved", "All stores")
        verdicts, _ = read_verdicts_since(verdict_path, position)
        saves = [v for v in verdicts if v.get("op") == "invoke"
                 and v.get("action") == "diceSaveList"]
        if (len(saves) != 2 or saves[1].get("decision") not in ("ALLOW", "CONFIRM")
                or saves[1].get("mask") != 0 or saves[1].get("source") != "delivered"):
            raise CheckFailure(f"{store}: expected fresh parked confirmation invoke, got {saves}")
        tap_node(nodes, "All stores")
        wait_for_rows(f"Saved list: {store}")
        record("dice-save-list", {"store": store, "invokes": len(saves)})

    def phase(name, mask, summary, *, rich, source="delivered"):
        deadline = time.monotonic() + 12
        while True:
            nodes = dump_ui_nodes(serial)
            if (find_node(nodes, summary) and bool(find_node(nodes, "Target")) == rich
                    and bool(find_node(nodes, "Food court")) == rich):
                break
            if time.monotonic() >= deadline:
                raise CheckFailure(f"{name}: unexpected DICE rows: {nodes}")
        verdicts, _ = read_verdicts_since(verdict_path, phase.position)
        fields = {"surface": "dice-errand", "mask": mask, "source": source}
        assert_has_verdict(verdicts, op="drive", **fields)
        assert_has_verdict(verdicts, op="admit", admit="allow")
        _, phase.position = read_verdicts_since(verdict_path, 0)
        capture_screenshot(serial, display, os.path.join(output, f"{name}.png"))
        record(name, {"mask": mask, "rich": rich, "verdicts": len(verdicts)})
        return nodes

    def transition():
        events = advance(2)
        if events[0].get("ack") != "ok\n" or events[1].get("rc") != 0:
            raise CheckFailure(f"DICE simulator event failed: {events}")

    phase.position = 0
    transition()
    nodes = phase("01-dice-park", 0, "Queens Center", rich=True)
    tap_node(nodes, "Start trip")
    nodes = phase("02-dice-depart", 0, "En route · demo ETA 35 min", rich=True)
    if find_node(nodes, "Start trip"):
        raise CheckFailure("Departure action remained visible after fresh admission")
    verdicts, _ = read_verdicts_since(verdict_path, 0)
    assert_has_verdict(verdicts, op="invoke", action="navigate", decision="ALLOW")
    transition()
    phase("03-dice-drive", 511, "Queens Center", rich=False)
    transition()
    phase("04-dice-repark", 0, "Arrived: Queens Center", rich=True)
    save_store("Target")
    save_store("Food court")
    wait_for_rows("Saved list: Target", "Saved list: Food court")
    capture_screenshot(serial, display, os.path.join(output, "04-dice-saved-lists.png"))
    record("dice-saved-lists-retained", {"stores": ["Target", "Food court"]})
    _, phase.position = read_verdicts_since(verdict_path, 0)
    advance(1)
    time.sleep(3)
    phase("05-dice-stale", 511, "Arrived: Queens Center", rich=False, source="never-delivered")
    daemon.terminate()
    daemon.wait(timeout=5)
    time.sleep(1.5)
    nodes = dump_ui_nodes(serial)
    if not find_node(nodes, "Policy service unavailable") or find_node(nodes, "Arrived: Queens Center"):
        raise CheckFailure(f"DICE service loss rendered unexpected rows: {nodes}")
    capture_screenshot(serial, display, os.path.join(output, "06-dice-service-loss.png"))
    record("06-dice-service-loss", {"unavailable": True})


def main(argv=None):
    parser = argparse.ArgumentParser(description=__doc__.splitlines()[0])
    parser.add_argument("out_dir", help="directory for screenshots, verdicts.jsonl, and report.json")
    parser.add_argument("--a2ui-qnx", default="/Users/dartbot/repos/a2ui-qnx",
                        help="path to built dart-technologies/a2ui-qnx checkout")
    parser.add_argument("--port", type=int, default=8788)
    parser.add_argument("--adb-serial", default="")
    parser.add_argument("--scenario", choices=("winter", "dice"), default="winter")
    parser.add_argument("--python", default=sys.executable,
                        help="Python interpreter for safety_signal_sim.py")
    args = parser.parse_args(argv)

    a2uid = os.path.join(args.a2ui_qnx, "build", "ports", "a2uid-linux")
    sim_script = os.path.join(args.a2ui_qnx, "scripts", "safety_signal_sim.py")
    for required in (a2uid, sim_script):
        if not os.path.exists(required):
            print(f"missing prerequisite: {required}", file=sys.stderr)
            return 2

    devices = run_adb(args.adb_serial, "devices", check=False).stdout
    if "\tdevice" not in devices:
        print("no connected adb device/emulator", file=sys.stderr)
        return 2

    os.makedirs(args.out_dir, exist_ok=True)
    verdict_path = os.path.join(args.out_dir, "verdicts.jsonl")
    report_path = os.path.join(args.out_dir, "report.json")
    for stale in (verdict_path, report_path):
        if os.path.exists(stale):
            os.unlink(stale)

    sock_dir = tempfile.mkdtemp(prefix="botopia-tx-")
    sock_path = os.path.join(sock_dir, "a2ui.sock")
    sig_path = os.path.join(sock_dir, "a2ui_signals.sock")

    display_id = driver_display_id(args.adb_serial)
    results = {"display_id": display_id, "port": args.port, "steps": []}

    def record(step, detail):
        entry = {"step": step, **detail}
        results["steps"].append(entry)
        print(f"PASS {step}: {json.dumps(detail)}")

    daemon = None
    sim = None
    vpos = 0
    try:
        run_adb(args.adb_serial, "shell", "cmd", "car_service", "emulate-driving-state", "park")
        run_adb(args.adb_serial, "reverse", f"tcp:{HOST_B_PORT}", f"tcp:{args.port}")

        daemon = start_daemon(a2uid, sock_path, sig_path, verdict_path, args.port)
        run_adb(args.adb_serial, "shell", "am", "force-stop", PACKAGE)
        run_adb(
            args.adb_serial, "shell", "am", "start", "--user", "current", "-W",
            "-n", ACTIVITY, "--ez", EXTRA_DICE if args.scenario == "dice" else EXTRA_WINTER,
            "true",
        )
        time.sleep(2.0)

        # 1. Untrusted startup (no signal delivered yet)
        if args.scenario == "winter":
            capture_screenshot(args.adb_serial, display_id,
                               os.path.join(args.out_dir, "01-untrusted.png"))
            nodes = dump_ui_nodes(args.adb_serial)
            assert_ui_state(nodes, summary=True, option=False, apply_enabled=False,
                            unavailable=False)
            vs, vpos = read_verdicts_since(verdict_path, vpos)
            assert_has_verdict(vs, op="drive", mask=511, source="never-delivered",
                               decisions={"apply": "REFUSE"})
            assert_has_verdict(vs, op="admit", admit="allow")
            record("untrusted", {"verdicts": len(vs)})

        # Start operator-side safety-signal simulator
        sim_cmd = [
            args.python, sim_script,
            "--signal-dev", sig_path,
            "--timeline", "park,drive,park,silence",
            "--manual", "--aaos-uxr",
            "--heartbeat-ms", "500", "--stale-ms", "2000",
        ]
        if args.adb_serial:
            sim_cmd += ["--adb-serial", args.adb_serial]
        sim = subprocess.Popen(
            sim_cmd, stdin=subprocess.PIPE, stdout=subprocess.PIPE,
            stderr=subprocess.PIPE, text=True,
        )

        def advance_sim(expected_events):
            sim.stdin.write("\n")
            sim.stdin.flush()
            events = []
            for _ in range(expected_events):
                line = sim.stdout.readline()
                if not line:
                    raise CheckFailure("safety_signal_sim exited early")
                events.append(json.loads(line))
            return events

        if args.scenario == "dice":
            dice_arc(args.adb_serial, display_id, args.out_dir, verdict_path, advance_sim,
                     daemon, record)
            results["result"] = "PASS"
            with open(report_path, "w", encoding="utf-8") as handle:
                json.dump(results, handle, indent=2)
            print("ALL DICE INTEGRATED TRANSACTION CHECKS PASSED")
            return 0

        # 2. Park + CheckBox toggle + Apply->Confirm reauthorization
        evs = advance_sim(2)
        if evs[0].get("ack") != "ok\n" or evs[1].get("rc") != 0:
            raise CheckFailure(f"park simulator event failed: {evs}")
        time.sleep(1.5)
        capture_screenshot(args.adb_serial, display_id, os.path.join(args.out_dir, "02-parked.png"))
        nodes = dump_ui_nodes(args.adb_serial)
        assert_ui_state(nodes, summary=True, option=True, apply_enabled=True, unavailable=False)
        vs, vpos = read_verdicts_since(verdict_path, vpos)
        assert_has_verdict(vs, op="drive", mask=0, source="delivered",
                           decisions={"option": "ALLOW", "apply": "CONFIRM"})
        assert_has_verdict(vs, op="admit", admit="allow")
        record("park", {"verdicts": len(vs)})

        # Tap Preheat cabin checkbox (live invoke select -> ALLOW)
        opt_node = find_node(nodes, "Preheat cabin")
        ox, oy = bounds_center(opt_node["bounds"])
        run_adb(args.adb_serial, "shell", "input", "tap", str(ox), str(oy))
        time.sleep(0.8)
        vs, vpos = read_verdicts_since(verdict_path, vpos)
        assert_has_verdict(vs, op="invoke", action="select", mask=0, source="delivered",
                           decision="ALLOW")
        record("checkbox-invoke", {"action": "select", "decision": "ALLOW"})

        # Tap Apply -> Confirm dialog -> tap Confirm (two live invoke applyWinterSetup -> CONFIRM)
        apply_node = find_node(nodes, "Apply")
        ax, ay = bounds_center(apply_node["bounds"])
        run_adb(args.adb_serial, "shell", "input", "tap", str(ax), str(ay))
        time.sleep(1.0)
        capture_screenshot(args.adb_serial, display_id, os.path.join(args.out_dir, "03-confirm-dialog.png"))
        dnodes = dump_ui_nodes(args.adb_serial)
        confirm_btn = find_node(dnodes, "Confirm", "Button")
        if confirm_btn is None:
            raise CheckFailure(f"Confirm dialog button missing: {dnodes}")
        cx, cy = bounds_center(confirm_btn["bounds"])
        run_adb(args.adb_serial, "shell", "input", "tap", str(cx), str(cy))
        time.sleep(1.0)
        vs, vpos = read_verdicts_since(verdict_path, vpos)
        invokes = [
            v for v in vs
            if v.get("op") == "invoke" and v.get("action") == "applyWinterSetup"
            and v.get("decision") == "CONFIRM" and v.get("mask") == 0
        ]
        if len(invokes) < 2:
            raise CheckFailure(f"expected >=2 CONFIRM invokes for Apply->Confirm, got {invokes}")
        record("apply-confirm-reauth", {"confirm_invokes": len(invokes)})

        # Open Apply confirmation dialog again, then transition to drive mid-dialog
        run_adb(args.adb_serial, "shell", "input", "tap", str(ax), str(ay))
        time.sleep(0.8)
        dnodes = dump_ui_nodes(args.adb_serial)
        if find_node(dnodes, "Confirm", "Button") is None:
            raise CheckFailure("expected Apply confirmation dialog open before drive transition")

        # 3. Drive: open dialog must close, Preheat cabin pruned, Apply refused
        evs = advance_sim(2)
        if evs[0].get("ack") != "ok\n" or evs[1].get("rc") != 0:
            raise CheckFailure(f"drive simulator event failed: {evs}")
        time.sleep(1.5)
        capture_screenshot(args.adb_serial, display_id, os.path.join(args.out_dir, "04-driving.png"))
        nodes = dump_ui_nodes(args.adb_serial)
        if find_node(nodes, "Confirm", "Button") is not None:
            raise CheckFailure("stale Apply confirmation dialog remained open while driving")
        assert_ui_state(nodes, summary=True, option=False, apply_enabled=False, unavailable=False)
        vs, vpos = read_verdicts_since(verdict_path, vpos)
        assert_has_verdict(vs, op="drive", mask=511, source="delivered",
                           decisions={"apply": "REFUSE"})
        assert_has_verdict(vs, op="admit", admit="allow")
        record("drive", {"dialog_dismissed": True, "verdicts": len(vs)})

        # 4. Repark: option and apply return
        evs = advance_sim(2)
        if evs[0].get("ack") != "ok\n" or evs[1].get("rc") != 0:
            raise CheckFailure(f"repark simulator event failed: {evs}")
        time.sleep(1.5)
        capture_screenshot(args.adb_serial, display_id, os.path.join(args.out_dir, "05-reparked.png"))
        nodes = dump_ui_nodes(args.adb_serial)
        assert_ui_state(nodes, summary=True, option=True, apply_enabled=True, unavailable=False)
        vs, vpos = read_verdicts_since(verdict_path, vpos)
        assert_has_verdict(vs, op="drive", mask=0, source="delivered",
                           decisions={"option": "ALLOW", "apply": "CONFIRM"})
        record("repark", {"verdicts": len(vs)})

        # 5. Heartbeat silence: daemon staleness fails closed while AAOS local UXR stays parked
        advance_sim(1)
        time.sleep(3.0)
        capture_screenshot(args.adb_serial, display_id, os.path.join(args.out_dir, "06-silence-stale.png"))
        nodes = dump_ui_nodes(args.adb_serial)
        assert_ui_state(nodes, summary=True, option=False, apply_enabled=False, unavailable=False)
        vs, vpos = read_verdicts_since(verdict_path, vpos)
        assert_has_verdict(vs, op="drive", mask=511, source="never-delivered",
                           decisions={"apply": "REFUSE"})
        record("silence-stale", {"verdicts": len(vs)})

        sim.stdin.write("\n")
        sim.stdin.flush()
        sim.wait(timeout=5)
        sim = None

        # 6. Service loss: stop a2uid-linux -> "Policy service unavailable", no demo fallback
        daemon.terminate()
        daemon.wait(timeout=5)
        daemon = None
        time.sleep(1.5)
        capture_screenshot(args.adb_serial, display_id, os.path.join(args.out_dir, "07-service-loss.png"))
        nodes = dump_ui_nodes(args.adb_serial)
        assert_ui_state(nodes, summary=False, option=False, apply_enabled=None, unavailable=True)
        record("service-loss", {"unavailable": True})

        # 7. Recovery: restart daemon + fresh park reading restores parked UI
        daemon = start_daemon(a2uid, sock_path, sig_path, verdict_path, args.port)
        sim_recover = subprocess.Popen(
            [args.python, sim_script, "--signal-dev", sig_path,
             "--timeline", "park:3", "--heartbeat-ms", "500", "--stale-ms", "2000"],
            stdout=subprocess.PIPE, stderr=subprocess.PIPE, text=True,
        )
        time.sleep(1.5)
        capture_screenshot(args.adb_serial, display_id, os.path.join(args.out_dir, "08-recovered.png"))
        nodes = dump_ui_nodes(args.adb_serial)
        assert_ui_state(nodes, summary=True, option=True, apply_enabled=True, unavailable=False)
        vs, vpos = read_verdicts_since(verdict_path, vpos)
        assert_has_verdict(vs, op="drive", mask=0, source="delivered",
                           decisions={"option": "ALLOW", "apply": "CONFIRM"})
        sim_recover.wait(timeout=10)
        record("recovery", {"verdicts": len(vs)})

        results["result"] = "PASS"
        with open(report_path, "w", encoding="utf-8") as handle:
            json.dump(results, handle, indent=2)
        print("ALL INTEGRATED TRANSACTION CHECKS PASSED")
        return 0
    except CheckFailure as exc:
        results["result"] = "FAIL"
        results["error"] = str(exc)
        with open(report_path, "w", encoding="utf-8") as handle:
            json.dump(results, handle, indent=2)
        print(f"FAIL: {exc}", file=sys.stderr)
        return 1
    finally:
        if sim and sim.poll() is None:
            sim.terminate()
            sim.wait(timeout=5)
        if daemon and daemon.poll() is None:
            daemon.terminate()
            daemon.wait(timeout=5)
        shutil.rmtree(sock_dir, ignore_errors=True)


if __name__ == "__main__":
    sys.exit(main())
