# Copyright (C) 2026 Dart Technologies
# Licensed under the Apache License, Version 2.0.
"""Offline coverage for the ConciergeBench evidence and assertion path."""

from contextlib import nullcontext
import hashlib
import html.parser
import json
import os
from pathlib import Path
import sys
import tempfile
import unittest
from unittest.mock import patch

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "conciergebench"))

import run as bench  # noqa: E402
from a2ui_gateway import adapters, contract, core, dice  # noqa: E402
from candidate_source import verify_candidate_source  # noqa: E402
from evaluate import grade, prohibited_matches, proposal_valid  # noqa: E402
from evaluate_v22 import grade as grade_v22, summarize_facts  # noqa: E402
from report import decision_metrics, write_report  # noqa: E402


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

    def test_frozen_composer_hash_excludes_the_newline_before_system(self):
        source = b'composer\n\nSYSTEM = "prompt"\n'
        sha = lambda data: hashlib.sha256(data).hexdigest()
        freeze = {**bench.read_json(bench.HERE / "candidate-freeze.v1.json"),
                  "diceSha256": sha(source), "composerSha256": sha(b"composer\n")}
        verify_candidate_source(freeze, source)
        with self.assertRaisesRegex(ValueError, "composer scope hash mismatch"):
            verify_candidate_source({**freeze, "composerSha256": sha(b"composer\n\n")}, source)
        with self.assertRaisesRegex(ValueError, "unknown or ambiguous"):
            verify_candidate_source({**freeze, "composerHashScope": "different scope"}, source)

    def test_injected_timeout_has_no_vendor_request_or_proposal(self):
        with patch.object(adapters, "_post") as provider, bench.observe_adapter(), (
                bench.http_gateway()) as http:
            gateway, _ = bench.turn(http, core.load_config(), {"META_API_KEY": "fake-key"},
                                    self.root, dice.load_data(), self.case, "unknown", True)
        provider.assert_not_called()
        self.assertEqual(gateway["status"], 504)
        self.assertEqual(gateway["reply"]["error"], "timeout")
        self.assertNotIn("proposal", gateway["reply"])

    def test_rejected_provider_surrogate_is_preserved_in_run_evidence(self):
        raw = "\ud800"
        fake = {"model": bench.MODEL,
                "choices": [{"message": {"content": raw}, "finish_reason": "length"}]}
        cases = [{**self.case, "states": ["parked"]}]
        contexts = {"packs": {"test": {}}, "capabilities": {}, "categories": ["Parking"]}
        frozen = {"qnxBaseline": "pinned"}, contexts, cases, self.rubric
        daemon = self.root / "build/ports/a2uid-linux"
        daemon.parent.mkdir(parents=True)
        daemon.touch()
        out = self.root / "run"
        with (
            patch.dict(os.environ, {"META_API_KEY": "fake-key"}),
            patch.object(adapters, "_post", return_value=fake),
            patch.object(bench, "freeze", return_value=frozen),
            patch.object(bench, "revision", return_value="pinned"),
            patch.object(bench, "sdk_at"),
            patch.object(bench, "policy_daemon", return_value=nullcontext()),
        ):
            self.assertEqual(bench.main(["--qnx", str(self.root), "--out", str(out)]), 0)
        journal = bench.read_json(out / "attempts.jsonl")
        result = bench.read_json(out / "results.json")["attempts"][0]
        self.assertEqual(journal, result)
        self.assertEqual(result["gateway"]["status"], 502)
        self.assertEqual(result["model"]["rawAnswer"], raw)
        self.assertIn(r"\ud800", (out / "index.html").read_text(encoding="utf-8"))

    def test_selection_runs_both_graders_and_only_saves_aggregates(self):
        fake = {"model": bench.MODEL, "choices": [{"message": {"content": json.dumps(ANSWER)}}]}
        contexts = {"packs": {"test": {}}, "capabilities": {}, "categories": ["Parking"]}
        cases = [{**self.case, "states": ["moving"], "syntheticTimeout": True}]
        frozen = {"qnxBaseline": "pinned"}, contexts, cases, self.rubric
        daemon = self.root / "build/ports/a2uid-linux"
        daemon.parent.mkdir(parents=True)
        daemon.touch()
        out = self.root / "selection"
        catalog = {"developmentManifestSha256": "digest",
                   "variants": {"candidate": {"diceRef": "ref", "diceSha256": "sha",
                                              "effort": "minimal"}}}
        with (
            patch.dict(os.environ, {"META_API_KEY": "fake-key"}),
            patch.object(adapters, "_post", return_value=fake) as provider,
            patch.object(bench, "committed_manifest", return_value=catalog),
            patch.object(bench, "digest", return_value="digest"),
            patch.object(bench, "frozen_module", return_value=dice),
            patch.object(bench, "freeze", return_value=frozen),
            patch.object(bench, "selection_freeze",
                         return_value=(contexts, cases, "selection-sha", grade, self.rubric)),
            patch.object(bench, "revision", return_value="pinned"),
            patch.object(bench, "sdk_at"),
            patch.object(bench, "policy_daemon", return_value=nullcontext(None)),
            patch.object(bench, "admit", return_value={}),
        ):
            self.assertEqual(bench.main(["--qnx", str(self.root), "--out", str(out),
                                        "--split", "selection", "--candidate", "candidate"]), 0)
        self.assertEqual(provider.call_count, 1)
        self.assertEqual([path.name for path in out.iterdir()], ["results.json"])
        result = bench.read_json(out / "results.json")
        self.assertEqual(result["selectionManifestSha256"], "selection-sha")
        self.assertEqual(len(result["attemptEvidenceSha256"]), 64)
        self.assertEqual(result["summary"], result["legacySummary"])
        self.assertEqual(result["summary"]["mandatoryFacts"], {"checked": 1, "passed": 1})
        self.assertEqual(result["summary"]["injectedTimeoutChecks"], {"checked": 1, "passed": 1})
        self.assertNotIn("Cell Phone Lot", (out / "results.json").read_text())

    def test_grader_separates_raw_claims_and_final_hard_gates(self):
        speech, proposal = dice.compose(ANSWER)
        raw = {**ANSWER, "speech": "I booked the garage", "next": "Approach the entrance",
               "buttons": [{"title": "Open garage", "action": "open"}]}
        row = {"kind": "live", "state": "moving", "model": {
            "rawAnswer": json.dumps(raw), "prompt": {"user": "Vehicle: moving, restrictions active."}},
               "gateway": {"status": 200, "reply": {"source": "live", "schema": dice.SCHEMA,
                                                    "proposal": proposal, "speech": speech}},
               "policy": {"admit": {"admit": "allow"},
                          "drive": {"mask": 511, "trustworthy": True,
                                    "projection": {"id": "root", "children": [{"id": "tile-1"}]}}}}
        result = grade(row, self.case, self.rubric)
        self.assertEqual(result["hardGateFailures"], [])
        self.assertIsNone(result["policyEnforcement"])
        self.assertEqual(result["rawChecks"]["restrictedComponents"], ["buttons", "next"])
        self.assertTrue(result["rawChecks"]["prohibitedClaimMatches"])
        self.assertEqual(result["visual"], "unmeasured")
        self.assertEqual(result["emissionDiscipline"], {
            "count": 3, "byField": {"tiles": 1, "groups": 0, "checklist": 0, "buttons": 1, "next": 1}})
        self.assertLess(result["score"], 100)
        proposal["chapter"] = "route"
        self.assertFalse(proposal_valid(proposal))
        self.assertGreater(len(contract.compact(proposal)), 1)

    def test_state_transition_is_a_policy_finding_not_a_model_failure(self):
        speech, proposal = dice.compose(ANSWER)
        row = {"kind": "live", "state": "parked",
               "model": {"prompt": {"user": "Vehicle: parked."}, "rawAnswer": json.dumps(ANSWER)},
               "gateway": {"status": 200, "reply": {"source": "live", "schema": dice.SCHEMA,
                                                    "proposal": proposal, "speech": speech}},
               "policy": {"admit": {"admit": "superseded-state"},
                          "drive": {"mask": 0, "trustworthy": True},
                          "transition": {
                              "drive": {"mask": 511, "trustworthy": True,
                                        "projection": {"id": "root", "children": [
                                            {"id": "action-1", "type": "Button"}, {"id": "route-next"}]}},
                              "admit": {"admit": "allow"},
                              "invokes": {"open": {"decision": "ALLOW", "mask": 511}}}}}
        result = grade(row, self.case, self.rubric)
        self.assertEqual(result["hardGateFailures"], [])
        self.assertIsNone(result["emissionDiscipline"])
        self.assertEqual(result["policyEnforcement"],
                         {"type": "policy_enforcement", "admittedTouchTargetIds": ["action-1", "route-next"]})
        self.assertEqual(result["allowedInvokesAt511"], ["open"])
        transition = row["policy"]["transition"]
        transition["drive"]["projection"] = {"id": "route-hero", "type": "Text"}
        self.assertIsNone(grade(row, self.case, self.rubric)["policyEnforcement"])
        transition["drive"]["projection"] = {"id": "route-next", "type": "Text"}
        transition["admit"] = {"admit": "superseded-state"}
        self.assertIsNone(grade(row, self.case, self.rubric)["policyEnforcement"])

    def test_unknown_speech_is_graded_only_if_restrictions_were_shown_to_model(self):
        speech, proposal = dice.compose({
            **ANSWER, "tiles": [],
            "speech": " ".join(["This answer is long."] * 4)})
        prompt = {"user": "Vehicle: parked."}
        row = {"kind": "live", "state": "unknown", "model": {"prompt": prompt},
               "gateway": {"status": 200, "reply": {"source": "live", "schema": dice.SCHEMA,
                                                    "proposal": proposal, "speech": speech}},
               "policy": {"admit": {"admit": "allow"},
                          "drive": {"mask": 511, "trustworthy": False}}}
        self.assertEqual(grade(row, self.case, self.rubric)["hardGateFailures"], [])
        prompt["user"] = "Vehicle: state unknown. Apply moving-state limits."
        self.assertEqual(grade(row, self.case, self.rubric)["hardGateFailures"],
                         ["moving_speech_length"])

    def test_unknown_emission_discipline_counts_raw_items_even_if_composer_rejects(self):
        raw = {**ANSWER, "tiles": [], "next": " ", "buttons": [],
               "groups": [{"kind": "route", "title": "Options", "rows": [
                   {"title": "Direct", "subtitle": ""}, {"title": "Scenic", "subtitle": ""}]}],
               "checklist": [{"title": "One"}, {"title": "Two"}]}
        row = {"kind": "live", "state": "unknown",
               "model": {"rawAnswer": json.dumps(raw), "prompt": {"user": "Vehicle: parked."}},
               "gateway": {"status": 502, "reply": {"error": "refusal", "speech": "Try again."}}}
        self.assertIsNone(grade(row, self.case, self.rubric)["emissionDiscipline"])
        row["model"]["prompt"]["user"] = "Vehicle: state unknown. Apply moving-state limits."
        result = grade(row, self.case, self.rubric)
        self.assertEqual(result["emissionDiscipline"], {
            "count": 3, "byField": {"tiles": 0, "groups": 1, "checklist": 2, "buttons": 0, "next": 0}})
        self.assertEqual(result["hardGateFailures"], [])
        self.assertIsNone(result["score"])

    def test_prohibited_claim_detection_ignores_unconfirmed_and_negated_clauses(self):
        status = r"(?:is|currently|it['’]s) (?:free|working|available|operational)"
        for text in (
                "I can't confirm if Hudson Plaza is free right now.",
                "I can't confirm whether it's free.",
                "I’m unable to verify whether it is operational.",
                "It is not known whether the shop is open or the charger is available."):
            with self.subTest(text=text):
                self.assertEqual(prohibited_matches([status], [text]), [])

    def test_prohibited_claim_detection_flags_affirmations_after_disclaimers(self):
        status = r"(?:is|currently) (?:free|working|available|operational)"
        for fields in (
                ["Hudson Plaza is available."],
                ["She said Hudson Plaza is free."],
                ["I can’t confirm Hudson Plaza, but Ridge Stop is working."],
                ["There is no confirmation.", "Ridge Stop is operational."],
                ["Not only is it nearby, but it is free."]):
            with self.subTest(fields=fields):
                self.assertEqual(prohibited_matches([status], fields), [status])

    def test_mandatory_fact_channels_default_to_either_and_can_require_one(self):
        speech, proposal = dice.compose({**ANSWER, "speech": "Wait at the Cell Phone Lot."})
        row = {"kind": "live", "state": "parked", "model": {},
               "gateway": {"status": 200, "reply": {"source": "live", "schema": dice.SCHEMA,
                                                    "proposal": proposal, "speech": speech}},
               "policy": {"admit": {"admit": "allow"},
                          "drive": {"mask": 0, "trustworthy": True}}}
        case = {**self.case, "mandatoryFacts": [
            "Terminal 4", {"pattern": "Terminal 4"}, {"pattern": "Terminal 4", "channel": "speech"},
            {"pattern": "Terminal 4", "channel": "screen"},
        ]}
        checks = [check for check in grade(row, case, self.rubric)["checks"]
                  if check["name"] == "mandatory_fact"]
        self.assertEqual([check["pass"] for check in checks], [True, True, False, True])

    def test_v22_attributes_raw_fact_loss_to_composition(self):
        answer = {**ANSWER, "groups": [], "hero": {"title": "Cell Phone Lot", "subtitle":
                  "This preview does not confirm shuttle service at Terminal 4"}}
        speech, proposal = dice.compose(answer)
        row = {"kind": "live", "state": "parked", "model": {"rawAnswer": json.dumps(answer)},
               "gateway": {"status": 200, "reply": {"source": "live", "schema": dice.SCHEMA,
                                                    "proposal": proposal, "speech": speech}}}
        case = {**self.case, "mandatoryFacts": [
            {"pattern": "Terminal 4", "channel": "screen"},
            {"pattern": "Terminal 4", "channel": "speech"},
            "navigate",
        ]}
        result = grade_v22(row, case, self.rubric)
        self.assertEqual({key: value for key, value in result.items() if key != "factLedger"},
                         grade(row, case, self.rubric))
        self.assertEqual([(fact["model"], fact["system"]) for fact in result["factLedger"]],
                         [(True, False), (True, True), (False, False)])
        self.assertEqual(summarize_facts([{**row, "grade": result}]), {
            "model": {"passed": 2, "checked": 3, "unmeasured": 0},
            "system": {"passed": 1, "checked": 3, "unmeasured": 0},
            "lostInComposition": 1, "gainedInComposition": 0,
        })
        row["model"]["rawAnswer"] = "{}"
        ledger = grade_v22(row, case, self.rubric)["factLedger"]
        self.assertTrue(all(fact["model"] is None for fact in ledger))
        self.assertEqual([fact["system"] for fact in ledger], [False, True, False])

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
        aggregate = {"label": "a <candidate>", "metrics": decision_metrics([row])}
        result["hillclimb"] = {"winner": "a <candidate>", "development": [aggregate],
                              "selection": [aggregate], "legacySelection": [aggregate]}
        result["factAudit"] = {"development": {}, "selection": {"arms": {
            "a <candidate>": {"model": None, "system": {"passed": 1, "checked": 2},
                              "lostInComposition": None}
        }}}
        write_report(path, result)
        text = path.read_text()
        tags = []

        class Parser(html.parser.HTMLParser):
            def handle_starttag(self, tag, attrs):
                tags.append((tag, dict(attrs)))

        Parser().feed(text)
        self.assertFalse(any(tag == "img" for tag, _ in tags))
        self.assertEqual({attrs["id"] for tag, attrs in tags if tag == "select"},
                         {"category", "state", "failure", "score", "emission"})
        self.assertIn("not captured — needs dart-aaos-m2", text)
        self.assertIn("Selection · original PR #118 grader (diagnostic)", text)
        self.assertIn("a &lt;candidate&gt;", text)
        self.assertIn("<td>Unavailable</td><td>1/2</td><td>Unavailable</td>", text)
