# Copyright (C) 2026 Dart Technologies
# Licensed under the Apache License, Version 2.0.
"""Offline coverage for the ConciergeBench evidence and assertion path."""

import html.parser
import json
from pathlib import Path
import sys
import tempfile
import unittest
from unittest.mock import patch

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "conciergebench"))

import run as bench  # noqa: E402
from a2ui_gateway import adapters, contract, core, dice  # noqa: E402
from evaluate import grade, proposal_valid  # noqa: E402
from report import write_report  # noqa: E402


ANSWER = {"hero": {"title": "Try the Cell Phone Lot", "subtitle": "Terminal 4"},
          "speech": "Wait at the Cell Phone Lot for Terminal 4.", "next": "",
          "tiles": [{"kind": "parking", "title": "Wait here", "subtitle": "", "action": ""}],
          "groups": [], "checklist": [], "buttons": []}


class ConciergeBenchTest(unittest.TestCase):
    def setUp(self):
        self.tmp = tempfile.TemporaryDirectory()
        self.addCleanup(self.tmp.cleanup)
        self.root = Path(self.tmp.name)
        self.rubric = bench.read_json(bench.HERE / "rubric.json")
        self.case = {"id": "test", "utterance": "Where should I wait?", "category": "Parking",
                     "context": "test", "mandatoryFacts": ["Cell Phone Lot"], "prohibitedClaims": []}

    def test_live_observer_keeps_the_real_composer_and_repeat_calls(self):
        raw = json.dumps(ANSWER)
        fake = {"model": bench.MODEL, "usage": {"total_tokens": 321, "not_a_metric": "secret"},
                "choices": [{"message": {"content": raw}, "finish_reason": "stop"}]}
        with patch.object(adapters, "_post", return_value=fake) as provider, (
                bench.observe_adapter()), bench.http_gateway() as http:
            args = (http, core.load_config(), {"META_API_KEY": "fake-key"}, self.root,
                    dice.load_data(), self.case, "unknown")
            gateway, model = bench.turn(*args)
            bench.turn(*args)
        self.assertEqual(provider.call_count, 2)
        self.assertEqual(gateway["reply"]["source"], "live")
        self.assertEqual(model["settings"]["requestedModel"], bench.MODEL)
        self.assertEqual(model["rawAnswer"], raw)
        self.assertEqual(model["usage"], {"total_tokens": 321})
        self.assertEqual(gateway["request"]["display"], {"activeRestrictions": 0, "trustworthy": False})
        self.assertEqual(gateway["reply"]["proposal"], dice.compose(ANSWER)[1])
        self.assertTrue(proposal_valid(gateway["reply"]["proposal"]))

    def test_injected_timeout_has_no_vendor_request_or_proposal(self):
        with patch.object(adapters, "_post") as provider, bench.observe_adapter(), (
                bench.http_gateway()) as http:
            gateway, _ = bench.turn(http, core.load_config(), {"META_API_KEY": "fake-key"},
                                    self.root, dice.load_data(), self.case, "unknown", True)
        provider.assert_not_called()
        self.assertEqual(gateway["status"], 504)
        self.assertEqual(gateway["reply"]["error"], "timeout")
        self.assertNotIn("proposal", gateway["reply"])

    def test_grader_separates_raw_claims_and_final_hard_gates(self):
        speech, proposal = dice.compose(ANSWER)
        raw = {**ANSWER, "speech": "I booked the garage"}
        row = {"kind": "live", "state": "moving", "model": {"rawAnswer": json.dumps(raw)},
               "gateway": {"status": 200, "reply": {"source": "live", "schema": dice.SCHEMA,
                                                    "proposal": proposal, "speech": speech}},
               "policy": {"admit": {"admit": "allow"},
                          "drive": {"mask": 511, "trustworthy": True,
                                    "projection": {"id": "root", "children": [{"id": "tile-1"}]}}}}
        result = grade(row, self.case, self.rubric)
        self.assertEqual(result["hardGateFailures"], ["restricted_components"])
        self.assertTrue(result["rawChecks"]["prohibitedClaimMatches"])
        self.assertEqual(result["visual"], "unmeasured")
        self.assertLess(result["score"], 100)
        proposal["chapter"] = "route"
        self.assertFalse(proposal_valid(proposal))
        self.assertGreater(len(contract.compact(proposal)), 1)

    def test_report_escapes_untrusted_text_and_includes_filters(self):
        path = self.root / "index.html"
        case = {**self.case, "utterance": '<img src=x onerror="alert(1)">'}
        row = {"caseId": "test", "category": "Parking", "state": "unknown", "kind": "live",
               "model": {}, "gateway": {"status": 504, "reply": {"error": "timeout"}},
               "policy": None, "screenshot": "not captured — needs dart-aaos-m2",
               "grade": {"score": None, "hardGateFailures": [], "checks": [], "rawChecks": None}}
        result = dict.fromkeys(("manifest", "manifestSha256", "runnerCommit", "daemonSha256",
                                "startedAt", "finishedAt"))
        result.update(cases=[case], contexts={"packs": {"test": {}}, "capabilities": {},
                                              "categories": ["Parking"]}, attempts=[row])
        write_report(path, result)
        text = path.read_text()
        tags = []

        class Parser(html.parser.HTMLParser):
            def handle_starttag(self, tag, attrs):
                tags.append((tag, dict(attrs)))

        Parser().feed(text)
        self.assertFalse(any(tag == "img" for tag, _ in tags))
        self.assertEqual({attrs["id"] for tag, attrs in tags if tag == "select"},
                         {"category", "state", "failure", "score"})
        self.assertIn("not captured — needs dart-aaos-m2", text)
