#!/usr/bin/env python3
# Copyright (C) 2026 Dart Technologies
# Licensed under the Apache License, Version 2.0 — see scripts/check-build-coverage.py.
"""Live wire probe: starts a built a2uid-linux and drives it over its real UDS seams
with the repo's reference Python guest client. Readings are SIMULATED."""
import json, os, subprocess, sys, tempfile, time
tree, mode = sys.argv[1], sys.argv[2]
sys.path.insert(0, os.path.join(tree, 'ports/guest/python'))
from a2ui_client import DriveClient, post_signal
d = tempfile.mkdtemp(prefix='probe-')
sock, sig = os.path.join(d, 'a2ui.sock'), os.path.join(d, 'sig.sock')
daemon = os.path.join(tree, 'build/ports/a2uid-linux')
import glob
if not os.path.isfile(daemon): daemon = [f for f in glob.glob(os.path.join(tree,'build/**/a2uid*linux*'),recursive=True) if os.path.isfile(f) and os.access(f, os.X_OK)][0]
args = [daemon, '--socket', sock, '--signal-dev', sig] + (['--admit-bind-state'] if mode == 'replay' else [])
p = subprocess.Popen(args, stdout=subprocess.DEVNULL, stderr=subprocess.PIPE)
for _ in range(100):
    if os.path.exists(sock) and os.path.exists(sig): break
    time.sleep(0.05)
def signal(mask):
    return post_signal(sig, {"display": "driver", "mask": mask, "source": "delivered", "maxStalenessMs": 60000}).strip()
def out(step, obj): print(json.dumps({"step": step, **obj}), flush=True)
try:
    c = DriveClient.unix(sock)
    fx = json.load(open(os.path.join(os.path.dirname(__file__), 'touch-voice.json')))['drive']
    if mode == 'invoke':
        out('signal', {"phase": "drive", "mask": 511, "ack": signal(511)})
        r = json.loads(c.transact_raw(fx))
        kids = [k['id'] for k in r['projection']['children']]
        out('drive', {"mask": r.get('mask'), "trustworthy": r.get('trustworthy'), "projected": kids, "decisions": r.get('decisions')})
        inv = json.loads(c.transact_raw({"op": "invoke", "action": "open", "display": "driver"}))
        out('guest-invoke', {"request": {"op": "invoke", "action": "open", "display": "driver"},
                             "decision": inv.get('decision'), "mask": inv.get('mask'), "actionToken": 'actionToken' in inv})
    else:
        out('signal', {"phase": "park", "mask": 0, "ack": signal(0)})
        raw = c.transact_raw(fx); r = json.loads(raw)
        txt = raw.decode(); i = txt.index('"projection":') + len('"projection":')
        dec = json.JSONDecoder(); _, end = dec.raw_decode(txt, i); proj = txt[i:end]
        adm = {"op": "admit", "token": r['token'], "projection": proj}
        out('parked-admit', {"admit": json.loads(c.transact_raw(adm)).get('admit')})
        out('signal', {"phase": "drive", "mask": 511, "ack": signal(511)})
        out('replayed-parked-admit', {"admit": json.loads(c.transact_raw(adm)).get('admit')})
finally:
    p.terminate(); p.wait()
