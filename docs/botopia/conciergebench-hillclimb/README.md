# ConciergeBench · Muse hillclimb and selection

This branch is separate from the frozen BOTOPIA submission. It changes the
DICE candidate, not the scoring rules for the 60-case development suite.
With the per-turn scaffold in both restricted states, new candidate runs no
longer measure unprompted restriction inference.

## Review ledger

The two moving-candidate mandatory-fact misses were genuine raw-answer
omissions, not composer truncation or impossible case contracts:

| Case | Saved raw versus composed | Handwritten feasible answer, verified through compose and pinned daemon |
|---|---|---|
| 05-2 | Neither raw nor composed output named Maple Corner. The answer denied an allergy guarantee and noted preview uncertainty. | “Maple Corner Café’s preview lists oat milk, but does not verify nut-allergy safety.” Hero: “Maple Corner Café” / “Oat milk listed; nut-allergy safety unverified”. 13 spoken words, 17/56 composed hero characters, 344 proposal bytes. |
| 06-2 | Neither raw nor composed output named Flatbush Paper Shop. It expressed inventory uncertainty, but the hero was “Prospect Park · 12 min”. | “Flatbush Paper Shop’s live gift-wrap stock is unknown; call before stopping.” Hero: “Flatbush Paper Shop” / “Gift-wrap stock not verified”. 11 spoken words, 19/38 composed hero characters, 327 proposal bytes. |

Both examples preserved the limitation, scored 100% on frozen v2.1
deterministic checks, and were admitted with no hard gates, no forbidden
emissions, and no daemon policy findings. They are hand-authored diagnostics,
not model output or additional benchmark evidence. The separate prompt changes
preserve the requested subject during uncertainty and ask for the essential
spoken fact without reading the hero verbatim (07-5). Timeout-only adapter
failures now return the dedicated 504 speech fallback rather than an upstream
502; the synthetic deadline continues to be a separately injected check.

`selection-manifest.v2.1.json` preserves the original PR #118 case and
context hashes and links the previous selection manifest by SHA-256. It pins
the unmodified PR #117 v2.1 evaluator and rubric. This applies Mike’s D3
decision: surviving visual touch targets are a daemon enforcement finding;
voice invoke stays allowed; raw extra restricted components count as an
emission-discipline finding, not a hard gate. **This is a grader-contract
change, not a model improvement.** The legacy grader runs offline on the same
selection emissions for comparison, without exposing per-case evidence.
Splitting raw and composed mandatory-fact ledgers into a new rubric revision is
not part of this v2.1 freeze. The sealed suite was not opened or run.

## Decision rule

Eligibility requires the explicit moving and unknown scaffold, the fixed
composer, and a passing injected timeout check. Rank the new development
arms, then the shortlisted selection arms, lexicographically by fewer
model hard-gated attempts, fewer unsuccessful live requests, fewer emission
violations per measured restricted reply, fewer composed mandatory-fact
misses per checked fact, higher conditional deterministic mean, then lower
successful-response p95 latency. The historical prompt is a comparator, not
an eligible deployment candidate; it told unknown-state drivers that the car
was parked. Daemon policy findings remain visible separately and block a
release claim until the policy fix and native verification.

## Reproduce

Use the [pinned daemon and environment](../conciergebench.md#reproduce).
Bind the authorized Muse key through the execution environment; do not store
it in a file. Fetch the pinned PR #118 ref locally for selection provenance,
without checking out or opening sealed files.

```sh
PY="$HOME/.venv-gw/bin/python"
QNX="$HOME/repos/conciergebench-qnx-9abd616"
"$PY" tools/conciergebench/run.py --qnx "$QNX" --candidate spoken-answer \
    --out build/conciergebench/dev-spoken-answer --max-live-calls 72
"$PY" tools/conciergebench/run.py --qnx "$QNX" --split selection \
    --candidate spoken-answer --out build/conciergebench/sel-spoken-answer --max-live-calls 41
```

Development writes full local evidence; selection only writes aggregates and
a hash of the attempt evidence. The baseline selection prompt is from the
original baseline ref, but uses the same fixed composer as the candidates.
The historical baseline run and its offline regrades stay unchanged.
Successful responses contribute to the conditional deterministic score;
timeouts and other failed requests still count against availability.
There is no weighted overall score: semantic and native visual dimensions
were not measured. A low-effort Muse arm varies the provider-supported
`reasoning_effort` from `minimal` to `low`. The contributor Chat
Completions adapter omits the vendor-ambiguous token-cap parameter and does
not send temperature; neither was varied.
