# Copyright (C) 2026 Dart Technologies. Licensed under the Apache License, Version 2.0.
import base64
import json
from pathlib import Path
import sys
import tempfile
import unittest
from unittest.mock import patch

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "conciergebench"))
import native


class NativeEvidenceTest(unittest.TestCase):
    def test_fresh_plan_checks_exact_live_budget_without_counting_synthetic_timeout(self):
        cases = [{"states": ["parked", "moving"]}] * 36
        cases[-1] = {**cases[-1], "syntheticTimeout": True}
        with patch.object(native.bench, "freeze", return_value=({}, {}, cases, {})), patch("builtins.print"):
            self.assertEqual(native.fresh_plan(72), ({}, {}, cases))
            with self.assertRaisesRegex(ValueError, "--max-live-calls 72"):
                native.fresh_plan(73)

    def test_fresh_gallery_labels_baseline_and_lists_failures_first(self):
        with tempfile.TemporaryDirectory() as tmp:
            root = Path(tmp)
            passing = {"caseId": "01-1", "state": "parked", "kind": "live"}
            failing = {**passing, "caseId": "01-2", "issues": [{"type": "clipped_text"}]}
            (root / "provenance.json").write_text(json.dumps({"runLabel": native.FRESH_LABEL}))
            (root / "native.jsonl").write_text("".join(json.dumps(r) + "\n" for r in (passing, failing)))
            page = root / "index.html"
            native.gallery(root, None, page)
            result = page.read_text()
            self.assertIn(f"<th>{native.FRESH_LABEL}</th><th>Candidate</th>", result)
            self.assertLess(result.index("01-2"), result.index("01-1"))
            self.assertEqual(result.count("<td>Not captured</td>"), 2)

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

    def test_hierarchy_ellipsis_is_truncation_not_missing_text(self):
        proposal = {"components": [{"id": "route-hero", "subtitle": "Valley Route · preview"}]}
        nodes = [{"bounds": "[0,0][50,50]", "text": "Valley Route · previ…"}]
        self.assertEqual(
            native.native_issues(proposal, {"id": "route-hero"}, nodes, [], "unknown"),
            [{"type": "clipped_text", "component": "route-hero", "text": "Valley Route · preview"}])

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
