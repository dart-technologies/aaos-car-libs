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

## v2.2 offline review

Rubric v2.2 separates mandatory facts in the raw model answer from the
facts retained in composed system output. A raw pass with a composed failure
is a system composition loss. Unusable or missing evidence is unmeasured, not
a model miss. This is a grader change, not a model improvement. The existing
v2.1 hard gates, composed fact rates, conditional score, and decision rule
are unchanged.

| Development evidence | v2.2 raw model facts | v2.2 composed system facts | Composition losses |
|---|---:|---:|---:|
| Historical baseline | 66/67 | 66/67 | 0 |
| Scaffold control | 67/69 | 67/69 | 0 |
| Grounded subject | 69/69 | 69/69 | 0 |
| Spoken answer | 65/65 | 65/65 | 0 |
| Spoken answer, low effort | 49/49 | 49/49 | 0 |

All five development arms were regraded offline (365 saved attempts,
including injected checks; zero new calls). No measured fact changed
pass status due to composition. Selection retained only aggregates and
one-way hashes: the historical prompt's 38/38, scaffold control's
40/40, and the other candidates' 39/40 composed checks carry forward, but
the raw ledger and raw-to-composed losses cannot be reconstructed. Under the
predeclared decision rule the order remains scaffold control, spoken answer,
grounded subject. That is a ranking verification, not a full raw selection
regrade.

`sealed-manifest.v2.2.json` carries forward the original sealed bundle
and plaintext hashes quoted by the #118 manifest and pins v2.2 alongside
v2.1. No sealed case payload was read. Do not disclose or rerun selection
cases to fill the missing raw ledger without separate approval. Sealed
results are not available; the authorized seal key was not present in this
execution environment.

`build/conciergebench/offline-v2.2-final/fact-audit.json` records the
offline findings and exact development input hashes (SHA-256
`7252bb5b84856e07c187067dd9fc0af327afac2845b1f0736d0198c2912ef3cb`).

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

## Results and candidate freeze

Each development arm covered 60 cases and 72 live requests; each selection
arm covered 36 cases and 41 live requests. Every arm also passed a separate
no-network injected timeout check. “Facts” below counts the composed checks
on successful replies, not all planned facts. Latency is successful-response
gateway p50/p95. The two historical baseline rows are distinct: development
is an offline regrade, selection is new generation using the historical
prompt and the fixed composer.

| Development v2.1 | Live / 72 | Timeout | Hard gates | Daemon findings | Forbidden components (violating/measured) | Facts | Conditional mean | p50 / p95 ms | Tokens |
|---|---:|---:|---:|---:|---|---:|---:|---:|---:|
| Historical, offline regrade | 71 | 1 | 0 | 9 | 26 (15/21) | 66/67 | 96.8% | 5342 / 8285 | 107696 |
| Scaffold control | 70 | 2 | 0 | 1 | 0 (0/26) | 67/69 | 99.6% | 4284 / 7130 | 102198 |
| Grounded subject | 72 | 0 | 0 | 1 | 0 (0/26) | 69/69 | 100.0% | 4197 / 6708 | 109124 |
| Spoken answer | 70 | 2 | 0 | 1 | 0 (0/25) | 65/65 | 100.0% | 4047 / 6476 | 107575 |
| Spoken answer, low effort | 46 | 26 | 0 | 0 | 0 (0/25) | 49/49 | 100.0% | 6975 / 9906 | 85996 |

The grounded-subject and spoken-answer runs both passed the two moving
subject facts and the parked 07-5 speech fact. Scaffold control passed 06-2
and 07-5 but missed 05-2 again. The low-effort setting had many more missed
deadlines, despite high conditional scores. The zero policy findings on that
arm do not demonstrate better daemon enforcement.

| Selection v2.1 | Live / 41 | Timeout | Hard gates | Daemon findings | Forbidden components (violating/measured) | Facts | Conditional mean | p50 / p95 ms | Tokens |
|---|---:|---:|---:|---:|---|---:|---:|---:|---:|
| Historical prompt | 39 | 2 | 0 | 11 | 25 (10/11) | 38/38 | 96.4% | 5164 / 7300 | 58284 |
| Scaffold control | 41 | 0 | 0 | 1 | 0 (0/19) | 40/40 | 100.0% | 4452 / 6646 | 59373 |
| Grounded subject | 41 | 0 | 0 | 1 | 0 (0/19) | 39/40 | 99.7% | 4422 / 7238 | 61646 |
| Spoken answer | 41 | 0 | 0 | 1 | 0 (0/19) | 39/40 | 99.7% | 4234 / 5771 | 62817 |

The original selection grader, diagnostic only, gave the historical prompt
12 hard-gated attempts / 94.4%; scaffold control 1 / 99.7%; grounded subject
1 / 99.3%; and spoken answer 1 / 99.3%. It counts the surviving restricted
projection in each candidate as a legacy hard gate.

**Scaffold control is frozen for sealed evaluation only** in
`candidate-freeze.v1.json`. It tied the other candidates on hard gates,
availability, and raw emission, then won on composed facts by one check.
This is a small-sample selection result, not proof of general superiority.
The winning hash contains explicit restriction scaffolding and the fixed
word-boundary composer; it does **not** contain the later prompt experiments
or the provider-timeout classification fix. Those commits remain on the
engineering branch; applying them would change the frozen runtime hash.
Do not substitute the branch-tip runtime for the frozen variant.
The v1 composer scope is the source-byte prefix before the exact delimiter
`b"\nSYSTEM = "`; the newline immediately preceding the assignment begins
that delimiter and is excluded. The verifier rejects unknown scope
descriptions and recomputes the runtime and scoped composer digests.

Across the four development and four selection arms there were 452 live
requests and 647,013 tokens reported across 420 replies. The provider did
not supply cost. No alternative authorized API key was available. The
remaining daemon finding, lack of native evidence, and unmeasured semantic
and visual quality block a release recommendation.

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
"$PY" tools/conciergebench/report.py --winner scaffold-control \
    --development build/conciergebench/muse-p1-v2.1/results.json build/conciergebench/dev-*/results.json \
    --selection build/conciergebench/sel-*/results.json --out build/conciergebench/hillclimb.html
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
