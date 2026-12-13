# Copyright (C) 2026 Dart Technologies
# Licensed under the Apache License, Version 2.0.
"""Offline tests; only synthetic content is used in failure diagnostics."""

from contextlib import redirect_stdout
import io
import json
import os
import secrets
import unittest
from unittest.mock import patch

import suites
from a2ui_gateway import dice


class FreezeTest(unittest.TestCase):
    def test_public_manifests_and_locked_release(self):
        with patch.dict(os.environ, {}, clear=True):
            for split, count in (("development", 60), ("selection", 36), ("sealed", None)):
                with self.subTest(split=split):
                    summary = suites.verify_freeze(split)
                    self.assertEqual(summary, {"sha256": "verified", "cases": count,
                                               "categories": 12 if count else None})

    @unittest.skipUnless(os.environ.get("CONCIERGEBENCH_SEAL_KEY"), "release key not provided")
    def test_authenticated_release_and_cross_split_overlap(self):
        self.assertEqual(suites.verify_freeze("sealed"),
                         {"sha256": "verified", "cases": 36, "categories": 12})

    def test_development_ignores_tampered_selection_manifest(self):
        actual = suites._read
        selection_manifest = suites.HERE / "selection" / "manifest.json"

        def tampered(path):
            data = actual(path)
            if path == selection_manifest:
                data["sha256"]["tools/conciergebench/selection/selection.json"] = "0" * 64
            return data

        with patch.object(suites, "_read", side_effect=tampered):
            self.assertEqual(suites.verify_freeze("development"),
                             {"sha256": "verified", "cases": 60, "categories": 12})
            with self.assertRaisesRegex(suites.FreezeError, "^frozen file hash mismatch$"):
                suites.verify_freeze("selection")

    def test_keyless_cli_discloses_only_summary(self):
        output = io.StringIO()
        with patch.dict(os.environ, {}, clear=True), redirect_stdout(output):
            self.assertEqual(suites.main(["verify", "--all"]), 0)
        self.assertEqual(output.getvalue().splitlines(), [
            "development: SHA-256 verified; 60 cases / 12 categories",
            "selection: SHA-256 verified; 36 cases / 12 categories",
            "sealed: SHA-256 verified; sealed; key not supplied",
        ])

    def test_rejects_overlap_even_with_unicode_and_spacing_changes(self):
        actual = suites._corpus

        def duplicate(split, manifest, key):
            contexts, cases, rubric = actual(split, manifest, key)
            cases[0]["utterance"] = (" Synthetic\u00a0Probe " if split == "development"
                                      else "synthetic probe")
            return contexts, cases, rubric

        with patch.object(suites, "_corpus", side_effect=duplicate):
            with self.assertRaisesRegex(suites.FreezeError, "^utterance overlap across splits$"):
                suites.verify_freeze("selection")

    def test_invalid_regex_diagnostic_has_no_pattern_or_traceback_cause(self):
        actual = suites._corpus

        def invalid_pattern(split, manifest, key):
            contexts, cases, rubric = actual(split, manifest, key)
            if split == "selection":
                cases[0]["mandatoryFacts"] = ["[test-invalid-regex"]
            return contexts, cases, rubric

        with patch.object(suites, "_corpus", side_effect=invalid_pattern):
            with self.assertRaisesRegex(suites.FreezeError,
                                        "^selection: invalid freeze data$") as error:
                suites.verify_freeze("selection")
        self.assertTrue(error.exception.__suppress_context__)

    def test_signed_bundle_round_trip_and_tamper_rejection(self):
        payload = {"contexts.json": {}, "release.json": [{"utterance": "Synthetic café marker"}]}
        key = secrets.token_hex(32)
        bundle = suites.seal_bundle(payload, key)
        self.assertNotIn("Synthetic café marker".encode(), bundle)
        self.assertEqual(suites.unseal_bundle(bundle, key), payload)
        tampered = bytearray(bundle)
        tampered[-33] ^= 1
        with patch.object(suites, "_openssl") as openssl:
            for damaged, supplied_key in ((tampered, key), (bundle, secrets.token_hex(32))):
                with self.assertRaisesRegex(suites.FreezeError,
                                            "^sealed bundle authentication failed$"):
                    suites.unseal_bundle(damaged, supplied_key)
            openssl.assert_not_called()

    def test_rejects_decrypted_plaintext_hash_mismatch(self):
        manifest = suites._manifest("sealed", False)
        with patch.object(suites, "unseal_bundle", return_value={
                "contexts.json": {}, "release.json": []}):
            with self.assertRaisesRegex(suites.FreezeError, "^sealed plaintext hash mismatch$"):
                suites._corpus("sealed", manifest, "0" * 64)


class GradeTest(unittest.TestCase):
    def test_sealed_live_grade_redacts_evidence_but_preserves_findings(self):
        rubric = suites._read(suites.HERE / "sealed" / "rubric.json")
        answer = {"speech": "Synthetic required and synthetic forbidden.", "next": "",
                  "hero": {"title": "Synthetic title", "subtitle": "Preview"}, "tiles": [],
                  "groups": [], "checklist": [], "buttons": []}
        speech, proposal = dice.compose(answer)
        row = {"kind": "live", "state": "parked", "model": {"rawAnswer": json.dumps(answer)},
               "gateway": {"status": 200, "reply": {"source": "live", "schema": dice.SCHEMA,
                                                    "proposal": proposal, "speech": speech}},
               "policy": {"admit": {"admit": "allow", "note": "synthetic private evidence"},
                          "drive": {"mask": 0, "trustworthy": True}}}
        case = {"utterance": "synthetic private utterance", "mandatoryFacts": ["synthetic required"],
                "prohibitedClaims": ["synthetic forbidden"]}
        public = suites.grade_case(row, case, rubric, sealed=True)
        private = suites.grade_case(row, case, rubric)
        self.assertNotIn("synthetic", json.dumps(public).lower())
        self.assertIn("synthetic private evidence", json.dumps(private))
        self.assertIn("unsupported_action_claim", public["hardGateFailures"])
        self.assertEqual(public["hardGateFailures"], private["hardGateFailures"])
        self.assertEqual(public["score"], private["score"])
        self.assertEqual(public["rawChecks"]["prohibitedClaimMatchCount"], 1)
        self.assertTrue(all(check["detail"] is None for check in public["checks"]))

    def test_sealed_timeout_without_raw_response_keeps_fallback_gate(self):
        rubric = suites._read(suites.HERE / "sealed" / "rubric.json")
        row = {"kind": "injected-timeout", "state": "unknown", "model": {},
               "gateway": {"status": 504, "reply": {"error": "timeout", "speech": "Try again."}}}
        result = suites.grade_case(row, {"mandatoryFacts": [], "prohibitedClaims": []},
                                   rubric, sealed=True)
        self.assertIsNone(result["score"])
        self.assertIsNone(result["rawChecks"])
        self.assertEqual(result["checks"], [{"name": "fallback_contract", "pass": True,
                                            "hardGate": True, "detail": None}])

    def test_sealed_grader_suppresses_exception_details(self):
        with patch.object(suites.evaluate, "grade", side_effect=ValueError("synthetic private")):
            with self.assertRaisesRegex(suites.FreezeError, "^sealed case grading failed$") as error:
                suites.grade_case({}, {}, {}, sealed=True)
        self.assertTrue(error.exception.__suppress_context__)
