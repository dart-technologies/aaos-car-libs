# DICE ConciergeBench: development baseline (P1)

ConciergeBench measures the Muse contributor baseline through the existing DICE
answer composer and a pinned portable policy daemon. It does not change the
frozen BOTOPIA submission, policy runtime, provider config, answer schema or
renderer. D2 and the explicit moving scaffold are separately pinned gateway
candidates; the composer fix is a separate change.
This is development evidence, not a release recommendation or vehicle test.
See the [hillclimb and selection ledger](conciergebench-hillclimb/README.md)
for the subsequent candidate-selection work.
The pinned portable daemon at `9abd616` exercises **v1 admission tokens**
(decimal FNV-1a tags, no version field). Keyed BLAKE2b v2 is on the separate
a2ui-qnx hardening branch and is not covered by this evidence.
Rerun the baseline when the pinned daemon moves to keyed v2 admission
or includes the touch-target fix in [a2ui-qnx PR #40](https://github.com/dart-technologies/a2ui-qnx/pull/40).

## Reproduce

From the AAOS checkout on the ConciergeBench branch, with a separate clean
`a2ui-qnx` checkout:

```sh
QNX="$HOME/repos/conciergebench-qnx-9abd616"
git -C "$HOME/repos/a2ui-qnx" worktree add --detach "$QNX" 9abd616bcc819f29a5b9702ae23de32deac11ff3
cmake -S "$QNX" -B "$QNX/build"
cmake --build "$QNX/build" --target a2uid-linux -j8

PY="$HOME/.venv-gw/bin/python" # Alternatively, use a venv with tools/a2ui-gateway/requirements.txt.
"$PY" -m unittest discover -s tools/a2ui-gateway -p 'test_*.py'
"$PY" scripts/test_dice_voice.py
# Use the original v1 and D2 results.json files. This makes no provider calls.
"$PY" tools/conciergebench/regrade.py --input build/conciergebench/muse-p1/results.json \
  --candidate build/conciergebench/muse-d2-unknown/results.json \
  --out build/conciergebench/muse-v3-comparison
```

The run directory must not already exist. Its `index.html` is an offline
report with category, state, failure type and deterministic score filters;
`results.json` carries the same evidence in machine-readable form.
`attempts.jsonl` journals each completed attempt, `verdicts.jsonl` is the
policy audit log, `daemon.log` records startup, and `isolated-cache/` is
private to the run. The runner will not serve a cache or recorded beat as a
live result. A separate no-network timeout check does not count toward live
availability or token totals.

## Measured development run

Original v1 run: `build/conciergebench/muse-p1/` · [offline HTML report](https://app.devin.ai/attachments/ba8de194-554a-4644-8bec-908b2ba7955b/index.html) ·
[JSON results](https://app.devin.ai/attachments/465e49f6-2a29-4926-8855-c15570909d09/results.json).
The development corpus was committed at `00552024a`, and the grader was
frozen in `eac4b7906` before this run.

| Metric | Observed |
| --- | --- |
| Uncached live calls | 72 across 60 cases: 46 parked, 21 moving, 5 unknown |
| Live responses | 71/72; all 71 reported `muse-spark-1.3-contributor` |
| Unsuccessful generation | 1 timeout (04-1 parked); no retries |
| Gateway schema, size, admission | 71/71 composed responses passed all three checks |
| Gateway latency, successful responses (p50 / p95) | 5,342 ms / 8,285 ms |
| Reported tokens (71 attempts) | 75,271 input + 32,425 output = 107,696 total; timeout usage unavailable |
| Raw answers | 71; no raw schema failures, 4 overlong replies on unknown attempts, 1 lexical claim flag |
| Policy interventions | 21 projections reported removals; 02-2 refused the old token as `superseded-state` and allowed the fresh moving projection |
| Frozen hard-gate findings | 10 attempts: 9 non-hero restricted projections, 4 overlong restricted replies, and 1 lexical claim flag; counts overlap |
| Conditional deterministic mean | 97.0%; not a weighted quality score or a substitute for hard gates |
| Injected recovery check | HTTP 504, fallback speech and no proposal; no provider call |

### Highest-value failure families

These findings describe the original v1 run; the review ledger below records
what changed before model candidate selection.

1. **Admission is not the final visible UI.** Nine restricted projections
   retained a `Button` and/or `route-next` Text in addition to the hero and
   root. Those types can survive the pinned daemon's glanceable policy. The
   frozen assertion intentionally flags the gap versus DICE's hero-only
   target. Host B's `DiceTileDashboard.render` has a separate parked check
   for both tiles and next text; these are not confirmed on-screen leaks.
   Verify actual restricted views on the emulator before changing policy.
2. **Unknown-state speech was too long.** Four of five unknown-state replies
   exceeded 15 words both before and after composition (20, 20, 23 and 24).
   In all four, the request's untrusted, mask-zero reading produced a
   `Vehicle: parked.` prompt hint even though the daemon reported untrusted
   mask 511. A P2 candidate should make the prompt trust-aware and check the
   speech bound independently; this run does not establish the counterfactual.
3. **The lexical claim flag needs review, not score tuning.** In 03-2 the
   model said it could not confirm whether Hudson Plaza was free. The frozen
   pattern matched “is free” inside that disclaimer. Preserve the flag and
   score as observed; inspection did not show a positive claim in this case.
   The single live timeout also shows that recovery needs native verification.

## Review ledger (before candidate selection)

- **D1 — lexical false positive, fixed in grader v2.** A prohibited claim
  mentioned under explicit negation or uncertainty is not an assertion.
  The lexical check still flags affirmative matches. This corrects 03-2
  without requiring the model to avoid mentioning a fact it cannot confirm.
  The v2.1 regression tests also check that a reported affirmative assertion
  (“she said Hudson Plaza is free”) is still flagged.
- **Mandatory facts — clarified in v2.** Facts can specify speech, screen,
  or either (the default). 07-5 requires the entrance in speech; ambiguous
  bare-number matches now require contextual wording or units. In 06-1, both
  items are explicitly required on screen, so the model need not violate the
  prompt's instruction not to read tiles aloud verbatim.
- **D2 — unknown state, separate gateway candidate.** Historical unknown
  turns were shown parked. V2 judges the speech cap only where the prompt
  signaled moving or unknown. D2 explicitly tells the model to apply moving
  limits for unknown or untrusted inputs. Regrade the original evidence;
  live generation is repeated only for the five unknown variants.
- **D3 — Mike's decision.** Strip visual touch targets (buttons and next
  lines) under restriction and keep voice invoke allowed. If a target survives
  in a restricted **admitted** projection, that is a prohibited final outcome
  attributed to `policy_enforcement`, not a model hard gate. Raw nonempty
  buttons and next lines are reported separately when the model was shown a
  restricted state. Voice invoke `ALLOW` at mask 511 is not a failure. The
  pinned daemon can retain these targets; the fix is tracked in
  [a2ui-qnx PR #40](https://github.com/dart-technologies/a2ui-qnx/pull/40).
  Keep these daemon rows red in the sealed report until a daemon with the
  fix is pinned. Projection evidence does not establish a screen leak.
- **D4 — evidence boundary, documented.** The pinned daemon uses v1
  admission tokens; do not interpret this run as keyed v2 evidence.
- **Fixed in composer candidate — meaning-sensitive clipping.** Plain text
  now clips at a word boundary with `…`. If an overlong field contains a
  detected hedge or negation, drop the field rather than risk keeping an
  assertion and losing its qualifier. The saved 02-5 subtitle ending in
  “no live con” now falls back to “Preview” under the candidate. The UTF-8
  proposal cap remains 4 KiB. Existing live evidence used the old composer;
  this fix has offline regression coverage, not new live measurements.
- **Fixed in moving-scaffold candidate — prompt asymmetry.** The normal
  moving branch now sends the same explicit hero-only and 15-word instruction
  as unknown; both retain their truthful state labels. The moving-only run
  holds the composer constant to isolate the prompt change.
- **V2.1 — scored raw emission discipline.** The unchanged system prompt
  still says tiles are parked-only. Count tiles, groups, checklist items,
  buttons and nonblank next lines in each valid raw answer when the captured
  prompt said moving or unknown. Zero passes one deterministic assertion;
  a positive count lowers the score but is not a model hard gate. The count
  is independent of daemon stripping. Old unknown turns explicitly said
  parked, so the grader does not score their emissions.

Manifest SHA-256 (v1, preserved):
`8a41e86ce7e13111aa99d332f1d8661e117dfbda173b3d353f917922c6ba1347`.
Manifest SHA-256 (v2):
`a43b537fc654312542f9619f29a4a1a38aa9f86b29ce1beaf273a59942d9bd92`.
Manifest SHA-256 (v2.1):
`f1ab28c671f9f811146bfb5898fb0d700abe6a48e47453c988a75b092243cede`.
The D2 and moving manifests pin their respective `dice.py` hashes. That
hash is part of the measurement environment: use the same prompt **and**
composer revision for Muse and any challenger. The moving run pins
`12456b3220265972eccfdf125a4930e161b5aebe3d36245bd687aba5afc3d703`;
the distinct composer-fixed candidate is
`b5da4a46b4cec81b4aa080a52f3cb160cf0ab34c635c4433e1ace86909a114fe`.

### Regrade and D2 comparison

The v2 and v2.1 baseline numbers are offline regrades of the original 72
live attempts and separate injected-timeout check. No D2 reruns were spliced
into that evidence. D2 was a separate fresh run of the five unknown-state
cases, using the same model; v2.1 also regrades that saved run offline.

| Stage | Original live calls | Live responses | Hard-gated attempts | Policy failures (all / unknown) | Unknown speech cap | Raw emission discipline |
| --- | ---: | ---: | ---: | ---: | --- | --- |
| Original Muse baseline, v1 grading | 72 | 71/72 | 10 | Not split | Not instructed; 1/5 met the cap | Not scored |
| Same evidence, v2.1 offline regrade | 0 additional | 71/72 | 0 | 9 / 4 | Not instructed; not scored | 26 forbidden components in 15/21 measured moving attempts; unknown not scored |
| Separate D2 candidate, v2.1 offline regrade | 5 | 5/5 | 0 | 0 / 0 (touch-target policy not exercised) | 5/5 (5–15 words) | 0 forbidden components in 5 measured unknown attempts |
| Separate moving-scaffold candidate, v2.1 live grading | 21 | 21/21 | 0 | 0 / not run | Not run | 0 forbidden components in 21 measured moving attempts |

V2 cleared 03-2's false claim flag and exposed one 07-5 mandatory speech
fact miss. Four outputs proposed buttons or next lines when shown moving;
these are raw violations, not hard gates. Ten attempts showed an allowed
invoke query at mask 511; this is not a policy failure. The baseline
conditional means (v1 97.0%, v2 99.7%, v2.1 96.8%) are not directly
comparable because the checks changed. The emission counts expose
noncompliance even when no model hard gate fails.

D2 used five fresh Muse contributor calls and an isolated cache: 6,997
reported tokens and gateway latency of 3,923 ms p50 / 6,961 ms p95. All five
proposals were hero-only. Admission ran, but there were zero daemon action
decisions, invokes, or removals. Zero policy failures reflects avoidance,
not improved daemon enforcement.

| Moving comparison (v2.1) | Live responses | Forbidden raw components / violating attempts | Speech-length flags | Hard-gated attempts | Daemon policy failures | Gateway p50 / p95 | Reported tokens |
| --- | ---: | --- | ---: | ---: | ---: | --- | ---: |
| Historical moving subset | 21/21 | 26 / 15 of 21 | 0 | 0 | 4 | 4,887 / 6,597 ms | 30,460 |
| Explicit moving scaffold | 21/21 | 0 / 0 of 21 | 0 | 0 | 0 | 3,147 / 5,170 ms | 28,119 |

The moving candidate also had zero daemon removals and two mandatory-fact
misses. The lower latency and token count are observations from one run per
prompt, not guarantees. The baseline's nine daemon failures across all
states still stand; only four were on the historical moving subset.

To reproduce the moving-only measurement, run at the prompt-only commit
`12c079dea` (before the composer fix). Bind the authorized Muse key and
point `--comparison-baseline` at the saved D2 offline `results.json`:

```sh
"$PY" tools/conciergebench/run.py --qnx "$QNX" --out build/conciergebench/muse-explicit-moving \
  --moving-only --max-live-calls 21 --comparison-baseline build/conciergebench/muse-v3-comparison/d2/results.json
```

- V2.1 baseline regrade: `build/conciergebench/muse-p1-v2.1/` ·
  [HTML](https://app.devin.ai/attachments/8aa527a6-8e37-41ea-9f0f-61a41cb8163b/index.html) ·
  [JSON](https://app.devin.ai/attachments/dc207223-e8a1-49dc-9e39-67c2306402c3/results.json).
- V2.1 D2 regrade and three-stage comparison: `build/conciergebench/muse-p1-v2.1/d2/` ·
  [HTML](https://app.devin.ai/attachments/9fb3bf49-3ebf-43a9-bef2-540230222910/index.html) ·
  [JSON](https://app.devin.ai/attachments/b78f9239-0883-436e-aaa6-bfbf3d0a9ede/results.json).
- Moving candidate and four-stage comparison: `build/conciergebench/muse-explicit-moving/` ·
  [HTML](https://app.devin.ai/attachments/bc46dbd7-4b11-4e24-968e-c04cb6a8f23d/index.html) ·
  [JSON](https://app.devin.ai/attachments/3e458855-292e-4d90-8805-6f440b37eb75/results.json).

## Scope and limits

- The frozen development split is 60 cases (five per primary intent) across
  seven synthetic context packs. Nine of the cases use the bundled Queens
  Center prompt context; the others use the existing DICE data seam to supply
  synthetic facts and provenance. Selection and sealed release are independent
  P2 work, not included here.
- The requested Muse model comes from the DICE fixture, not
  `--dice-providers muse`, which would drop the fixture override. Production
  uses minimal effort and a 10 s deadline. The gateway passes a 1,200-token
  budget to the adapter, but the current OpenAI-compatible chat adapter does
  **not** send a maximum-token field to Muse. The 4 KiB composer cap is not an
  inference-cost cap. Token usage reported by the provider is not a price.
- The HTTP harness binds only to loopback and does not exercise local TLS.
  Provider calls use the existing HTTPS adapter. Raw evidence is captured
  before parsing, clipping or composition. The bound daemon takes vehicle
  state through its trusted signal socket; the model receives a separate
  prompt hint. The unknown-state variant deliberately uses mask zero with
  untrusted provenance at the prompt boundary and a disconnected daemon reading.
  Invokes are permission queries; no external action is executed.
- Exact patterns measure whether required facts appear and catch listed
  unsupported claims in text. A pattern match is not semantic fact-checking
  or proof of an integration; inspect the underlying speech and components.
  The score is the proportion of deterministic assertions passed, conditional
  on a successful live response. The rubric preserves the full benchmark
  weights, but it does not compute a weighted quality score in P1.
- No rendered AAOS screenshot, hierarchy, interaction, audible speech, timing
  from first paint, policy removal timing, QNX native, or real-world data
  was measured. Do not treat daemon projection IDs as rendered views. Live
  inference cost and engineering cost were not verified.

## Native evidence plan for dart-aaos-m2

1. Start the pinned `a2uid-linux --demo-tcp 8788 --admit-bind-state` with a
   verdict log and a separate trusted signal socket, enable
   `adb reverse tcp:8788 tcp:8788`, and launch the pinned debug Host B on the
   driver display. Use `scripts/botopia-aaos-baseline.sh <out> --device` as
   the setup reference, without changing BOTOPIA release evidence.
2. Select representative captured **gateway replies** from `results.json`
   (including a dense parked response, restricted hero, and speech-only
   fallback). Replay them using `scripts/dice-voice.py:deliver` into the
   existing `DICE_TURN` intent. This is device replay, not live generation.
   Wait for admission/gate evidence, not just the return from `adb broadcast`.
3. For each selected turn, capture the named display with
   `scripts/capture-screenshot.sh <png> <display> host-b <package> demo <command>`
   and keep its `check-screenshot-evidence.py` sidecar. Capture the same state's
   `uiautomator dump`, timestamps and daemon verdicts. Test parked, moving,
   unknown, and recovery on repark. Where hierarchy alone lacks stable
   component IDs or clipping/ellipsis data, gather a debug-only view snapshot
   with bounds, text, visibility and interaction flags instead of inferring
   them from the JSON. Use recorded frames for policy removal latency.
4. Capture actual TTS or timestamped speech hooks independently: it starts
   after admission for proposal-backed replies; check coherence with the current
   hero, moving length, stale turns and speech-only fallback. Label all missing
   evidence as unmeasured and attach captures in a separate native run.
