# Copyright (C) 2026 Dart Technologies. Licensed under the Apache License, Version 2.0.
import base64
import json
from pathlib import Path
import sys
import tempfile
import unittest

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "conciergebench"))
import native


class NativeEvidenceTest(unittest.TestCase):
    def test_tts_and_layout_are_not_inferred_from_hierarchy_text(self):
        value = base64.b64encode(b"Preview only").decode()
        frame, speech = native.parse_probes([
            f"tts old 0 {value}", "begin case", "frame", f"text true {value}", "end-frame",
            f"tts new 0 {value}",
        ], "case")
        proposal = {"components": [{"id": "route-hero", "title": "Preview only"}]}
        nodes = [{"bounds": "[0,0][50,50]", "text": "Preview only"}]
        projected = {"id": "route-hero"}
        self.assertEqual(native.native_issues(proposal, projected, nodes, frame, "parked"),
                         [{"type": "clipped_text", "component": "route-hero", "text": "Preview only"}])
        self.assertEqual(speech, [{"utteranceId": "new", "result": 0, "text": "Preview only"}])

    def test_distinguishes_policy_retention_from_native_touch_leak(self):
        proposal = {"components": [{"id": "button", "title": "Save", "action": "save"}]}
        projection = {"id": "root", "children": [{"id": "button"}]}
        self.assertEqual(native.native_issues(proposal, projection, [], [], "moving"),
                         [{"type": "daemon_retained_host_hidden", "component": "button"}])
        nodes = [{"bounds": "[0,0][30,20]", "text": "Save"}]
        self.assertEqual(native.native_issues(proposal, projection, nodes, [], "moving"),
                         [{"type": "restricted_target_visible", "component": "button"}])

    def test_gallery_pairs_attempts_and_marks_missing_candidates(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            left, right = root / "left", root / "right"
            left.mkdir()
            right.mkdir()
            row = {"caseId": "<case>", "state": "moving", "kind": "live", "screenshot": "001.png"}
            for folder, rows, image in ((left, [row, {**row, "caseId": "parked only"}], b"left"),
                                        (right, [row], b"right")):
                (folder / "native.jsonl").write_text("".join(json.dumps(r) + "\n" for r in rows))
                (folder / "001.png").write_bytes(image)
            page = root / "index.html"
            native.gallery(left, right, page)
            result = page.read_text()
            self.assertIn("&lt;case&gt;", result)
            self.assertIn("data:image/png;base64,bGVmdA==", result)
            self.assertIn("data:image/png;base64,cmlnaHQ=", result)
            self.assertIn("Not captured", result)
