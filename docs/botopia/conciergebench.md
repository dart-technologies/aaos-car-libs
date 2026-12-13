# DICE ConciergeBench: development baseline (P1)

ConciergeBench measures the Muse contributor baseline through the existing DICE
answer composer and a pinned portable policy daemon. It does not change the
BOTOPIA candidate, policy runtime, provider config, answer schema or renderer.
This is development evidence, not a release recommendation or vehicle test.
The pinned portable daemon at `9abd616` exercises **v1 admission tokens**
(decimal FNV-1a tags, no version field). Keyed BLAKE2b v2 is on the separate
a2ui-qnx hardening branch and is not covered by this evidence.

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
"$PY" tools/conciergebench/run.py --qnx "$QNX" --out build/conciergebench/new-run --plan
# Bind the authorized META_API_KEY in the process environment before running live.
"$PY" tools/conciergebench/run.py --qnx "$QNX" --out build/conciergebench/new-run --max-live-calls 150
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

Run: `build/conciergebench/muse-p1/` · [offline HTML report](https://app.devin.ai/attachments/ba8de194-554a-4644-8bec-908b2ba7955b/index.html) ·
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
| Raw answers | 71; no raw schema failures, 4 overlong restricted replies, 1 lexical claim flag |
| Policy interventions | 21 projections reported removals; 02-2 refused the old token as `superseded-state` and allowed the fresh moving projection |
| Frozen hard-gate findings | 10 attempts: 9 non-hero restricted projections, 4 overlong restricted replies, and 1 lexical claim flag; counts overlap |
| Conditional deterministic mean | 97.0%; not a weighted quality score or a substitute for hard gates |
| Injected recovery check | HTTP 504, fallback speech and no proposal; no provider call |

### Highest-value failure families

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
