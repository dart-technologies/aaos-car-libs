#!/usr/bin/env python3
# Copyright (C) 2026 Dart Technologies
# Licensed under the Apache License, Version 2.0.
"""Apply the committed v2 rules to saved v1 development evidence without network I/O."""

import argparse
import datetime as dt
from pathlib import Path

from run import HERE, ROOT, digest, freeze, read_json, revision, write_json
from evaluate import grade
from report import summarize, write_report


def comparison_row(label, calls, attempts):
    return {"label": label, "liveCalls": calls,
            "all": summarize({"attempts": attempts}),
            "unknown": summarize({"attempts": [row for row in attempts if row["state"] == "unknown"]})}


def regrade(source, manifest, contexts, cases, rubric):
    if (source.get("schema") != "dice.conciergebench.results.v1"
            or source.get("manifestSha256") != manifest["previousManifestSha256"]
            or source["manifest"]["qnxBaseline"] != manifest["qnxBaseline"]
            or source["contexts"] != contexts):
        raise ValueError("input is not the frozen v1 development evidence")
    planned = {(case["id"], state, "live") for case in cases for state in case["states"]}
    planned.update((case["id"], case["states"][0], "injected-timeout")
                   for case in cases if case.get("syntheticTimeout"))
    attempts = source["attempts"]
    if len(attempts) != len(planned) or {
            (row["caseId"], row["state"], row["kind"]) for row in attempts} != planned:
        raise ValueError("input evidence does not exactly cover the v1 development variants")
    by_id = {case["id"]: case for case in cases}
    rows = [{**row, "v1Grade": row["grade"], "grade": grade(row, by_id[row["caseId"]], rubric)}
            for row in attempts]
    return rows, [
        comparison_row("Muse baseline · original v1 grading", source["plannedLiveCalls"], attempts),
        comparison_row("Muse baseline · v2 offline regrade", 0, rows),
    ]


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--input", type=Path, required=True, help="original v1 results.json")
    parser.add_argument("--out", type=Path, required=True, help="new output directory")
    args = parser.parse_args()
    manifest, contexts, cases, rubric = freeze("regrade")
    source = read_json(args.input)
    rows, comparison = regrade(source, manifest, contexts, cases, rubric)
    args.out.mkdir(parents=True, exist_ok=False, mode=0o700)
    result = {**source, "schema": "dice.conciergebench.results.v2",
              "manifest": manifest, "manifestSha256": digest(HERE / "manifest.json"),
              "runnerCommit": revision(ROOT), "sourceEvidenceRunnerCommit": source["runnerCommit"],
              "sourceEvidenceSha256": digest(args.input), "regradedAt": dt.datetime.now(
                  dt.timezone.utc).isoformat(), "runLabel": comparison[-1]["label"],
              "plannedLiveCalls": 0, "contexts": contexts, "cases": cases, "rubric": rubric,
              "attempts": rows, "comparison": comparison, "summary": comparison[-1]["all"]}
    write_json(args.out / "results.json", result)
    write_report(args.out / "index.html", result)
    print(f"Regraded {len(rows)} saved attempts with 0 live calls: {args.out}")


if __name__ == "__main__":
    main()
