#!/usr/bin/env python3
# Copyright (C) 2026 Dart Technologies
# Licensed under the Apache License, Version 2.0.
"""Regrade saved development attempts; compare selection only on recoverable metrics."""

import argparse
from fractions import Fraction
import json
from pathlib import Path

from candidate_source import verify_candidate_source
from run import DICE_SOURCE, HERE, ROOT, committed_manifest, digest, git_file, read_json, write_json
from evaluate_v22 import grade, summarize_facts
from report import decision_metrics


def regrade(source, cases, rubric):
    by_id = {case["id"]: case for case in cases}
    planned = {(case["id"], state, "live") for case in cases for state in case["states"]}
    planned.update((case["id"], case["states"][0], "injected-timeout")
                   for case in cases if case.get("syntheticTimeout"))
    attempts = source["attempts"]
    if len(attempts) != len(planned) or {
            (row["caseId"], row["state"], row["kind"]) for row in attempts} != planned:
        raise ValueError("saved evidence must exactly cover the frozen development variants")
    rows = []
    for row in attempts:
        upgraded = grade(row, by_id[row["caseId"]], rubric)
        compatible = {key: value for key, value in upgraded.items() if key != "factLedger"}
        if json.dumps(compatible, sort_keys=True) != json.dumps(row["grade"], sort_keys=True):
            raise ValueError("v2.2 regrade changed a saved v2.1 result")
        rows.append({**row, "v2_1Grade": row["grade"], "grade": upgraded})
    return rows


def decision_key(metrics):
    emission, facts = metrics["emissionDiscipline"], metrics["mandatoryFacts"]
    injected = metrics["injectedTimeoutChecks"]
    if not injected["checked"] or injected["passed"] != injected["checked"]:
        raise ValueError("ineligible candidate: no passing injected timeout check")
    return (
        metrics["hardGateAttempts"],
        metrics["unsuccessful"],
        Fraction(emission["violatingAttempts"], emission["measuredAttempts"]),
        Fraction(facts["checked"] - facts["passed"], facts["checked"]),
        -metrics["conditionalDeterministicMean"],
        metrics["gatewayP95Ms"],
    )


def selection_comparison(selection, freeze, manifest_sha):
    expected = {"historical-baseline", "scaffold-control", "grounded-subject", "spoken-answer"}
    if (len(selection) != len(expected) or {arm["runLabel"] for arm in selection} != expected
            or any("attempts" in arm or arm["selectionManifestSha256"] != manifest_sha for arm in selection)):
        raise ValueError("expected aggregate-only evidence from the frozen v2.1 selection suite")
    arms = [arm for arm in selection if arm["runLabel"] != "historical-baseline"]
    ranking = sorted(arms, key=lambda arm: decision_key(arm["summary"]))
    return {
        "ranking": [arm["runLabel"] for arm in ranking],
        "frozenWinnerUnchanged": ranking[0]["runLabel"] == freeze["id"],
        "rawStatus": "unrecoverable_from_aggregate_only_evidence",
        "arms": {
            arm["runLabel"]: {"model": None, "system": arm["summary"]["mandatoryFacts"],
                              "lostInComposition": None, "gainedInComposition": None}
            for arm in selection
        },
    }


def main(argv=None):
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--development", nargs="+", required=True, type=Path)
    parser.add_argument("--selection", nargs="+", required=True, type=Path)
    parser.add_argument("--out", required=True, type=Path)
    args = parser.parse_args(argv)
    manifest = committed_manifest("manifest.v2.2.json")
    previous = digest(HERE / "manifest.json")
    if (manifest["previousManifestSha256"] != previous
            or any(digest(ROOT / path) != sha for path, sha in manifest["sha256"].items())):
        parser.error("v2.2 regrade inputs do not match frozen hashes")
    cases, rubric = read_json(HERE / "development.json"), read_json(HERE / "rubric.json")
    version = read_json(HERE / "rubric.v2.2.json")
    freeze = committed_manifest("candidate-freeze.v1.json")
    verify_candidate_source(freeze, git_file(freeze["diceRef"], DICE_SOURCE))
    selection = selection_comparison([read_json(path) for path in args.selection], freeze,
                                     digest(HERE / "selection-manifest.v2.1.json"))
    audit = {"rubric": version, "manifestSha256": digest(HERE / "manifest.v2.2.json"),
             "selection": selection, "development": {}, "liveCalls": 0}
    args.out.mkdir(parents=True, exist_ok=False)
    for path in args.development:
        source = read_json(path)
        if source["manifestSha256"] != previous or source["cases"] != cases:
            parser.error(f"not frozen v2.1 evidence: {path}")
        label = source["runLabel"]
        rows = regrade(source, cases, rubric)
        facts = summarize_facts(rows)
        audit["development"][label] = {"facts": facts, "v2_1": decision_metrics(rows),
                                       "sourceEvidenceSha256": digest(path)}
        output = args.out / path.parent.name
        output.mkdir()
        write_json(output / "results.json", {
            **source, "attempts": rows, "factLedgerSummary": facts, "rubricV2_2": version,
            "v2_2ManifestSha256": audit["manifestSha256"], "sourceEvidenceSha256": digest(path),
            "regradeLiveCalls": 0,
        })
        print(f"{label}: regraded {len(rows)} saved attempts with 0 live calls")
    write_json(args.out / "fact-audit.json", audit)
    print("Selection ranking (unchanged inputs): " + ", ".join(selection["ranking"]))
    print("Selection raw ledger unavailable: only aggregates and a one-way digest were retained.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
