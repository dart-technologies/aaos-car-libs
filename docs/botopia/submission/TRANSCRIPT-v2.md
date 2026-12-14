# BOTOPIA 60-second video (v2, product-led): transcript and audio description

File: [botopia-60s-v2.mp4](botopia-60s-v2.mp4). Captions are burned in and also ship as a subtitle track and [botopia-60s-v2.en.srt](botopia-60s-v2.en.srt). Narration is synthetic (Piper TTS); the DICE line is DICE's own recorded TTS. The first version stays available as the fallback: [botopia-60s.mp4](botopia-60s.mp4), [TRANSCRIPT-v1.md](TRANSCRIPT-v1.md).

| Time | On screen | Audio |
| --- | --- | --- |
| 0:00 | Full-screen AAOS emulator capture (Host B with the real `a2uid` policy daemon). Parked: the agent-proposed checkout dialog "Confirm preview reservation?" (Preview · no payment or real booking) is open over the Samsung appointment. Overlay: "AI proposes checkout." | Narrator: In a moving car, AI cannot police itself. It proposes. Independent policy removes it. |
| 0:04 | The simulated driving signal is sent (mask 511). The dialog and every touch control disappear; the cockpit shows only the amber Driving pill and "Samsung 6:30 · Entrance B". A brief "Updating…" state flashes for about 0.3 s while the surface is re-admitted. Overlay: "Car moves. Policy removes it." | (continues) |
| 0:08 | Live Devin screen recording: the lead AIDV Product Engineer thread, zoomed on the original forwarded mission ("Dart AIDV Product Engineer — BOTOPIA Execution Order… You are Dart Technologies' autonomous Product Engineer"). Overlay: "One mission to one Bot". | Narrator: Devin's Product Engineer Bot built this, delegating specialists to real Outposts. |
| 0:10 | Live Devin screen recording: the Bot's sidebar with its BOTOPIA, ConciergeBench and Runtime hardening session folders and their PR badges. Overlay: "Delegates to specialist sessions". | |
| 0:12 | Live Devin screen recording: Settings → Environment → Outposts, listing `dart-aaos-m2` (macOS) and `dart-qnx-linode` (Linux). Overlay: "Runs on real Outposts". | |
| 0:14 | The Mac mini Outpost during a Devin test run: Bot sidebar, AAOS emulator and its driver display. Overlay: "Specialists build and verify". | |
| 0:16 | Full-screen DICE route comparison, Hudson Yards to Queens Center, direct vs diner stop. Tag: "AAOS emulator capture · cached DICE turn · simulated trip". Overlay: "Route comparison, rendered natively". | DICE: Queens Center is about 35 minutes. The diner adds 8 minutes in this preview. |
| 0:22 | DICE contextual appointment: Samsung Experience Store, 6:30, entrance B, with appointment slots. Overlay: "Your 6:30 appointment". | Narrator: All native, all AI-generated. |
| 0:25 | DICE EV charging: nearby chargers compared, 0.4 mi and 80% in 25 min. Overlay: "Chargers compared at a glance". | |
| 0:29 | Discovery. The sealed T3 case `trailing-embedded-nul`: the request `{"op":"invoke","action":"checkout"}` followed by a highlighted raw NUL byte. Overlay: "Sealed challenge finds a flaw". | Narrator: A sealed challenge found a hidden NUL byte that the parser mistook for the end of input. |
| 0:33 | Failing evidence on `a2ui-qnx` 6d4d6c6. Expected `error: "malformed"`; observed `"action": "checkout", "decision": "REFUSE"` (Linux TCP replay). Note on screen: still refused, so a conformance defect, not a fail-open. The regression test re-run on the pre-fix commit: `FAIL: 13 tests, 2 failures`. Overlay: "Bad input not rejected". | |
| 0:37 | Remediation: the four added lines in `core/bounded_json.cc` from PR #25, which reject a raw NUL as malformed; an escaped `\u0000` stays valid. Overlay: "Challenge agent fixes the parser". | Narrator: The challenge agent fixed it. A separate reviewer verified it. |
| 0:41 | Verification on 9abd616: the reply is now `{"error":{"category":"malformed","message":"raw NUL in JSON input"}}`; `PASS: 13 tests, 0 failures`; "The regression test now guards every change." Overlay: "Separate reviewer confirms the fix". | |
| 0:43 | Live Devin screen recording of the separate review session: "Starting independent review of a2ui-qnx PR #25…" then "I approved a2ui-qnx#25. The NUL check fails closed on every transport…". Overlay: "Reviewer reruns and approves". | |
| 0:45 | ConciergeBench on native AAOS: a baseline-prompt and a frozen-candidate screenshot of the same driving case. "Attempts with a recorded mismatch: 9 → 2 of 72" (60 development cases, AAOS emulator, simulated driving state). Overlay: "Tuned prompt, fewer mismatches". | Narrator: Tuning cut native mismatches from nine to two. |
| 0:48 | "3 genuine defects fixed and independently reviewed" in the competition build: caller-tag check, malformed child lists, raw NUL parsing. A 4th fix, touch targets while driving, stays on the separate hardening branch. | Narrator: Three defects fixed. Zero observed fail-opens in sealed testing. |
| 0:51 | "0 observed policy fail-opens in the tested sealed corpus. No prohibited control or action got through": 113 sealed scenarios, 603 assertions. Recorded native QNX evidence: `BOTOPIA QNX equivalence: PASS (37 cases × 3 paths)`. | |
| 0:54 | Close over the blurred DICE route view. "FOR AUTOMAKERS". "Ship AI-generated cockpit features / with policy evidence on every update". Three short points: "No hand-built screens — AI lays out native car UI"; "Policy outside the AI — the vehicle decides what shows"; "Evidence on every change — assurance reruns on each build". "Built by Devin for Dart Technologies · BOTOPIA". Disclaimer: simulated vehicle signals; AAOS emulator; QNX in QEMU; not validated on a real vehicle; no ASIL or safety certification claimed. | Narrator: Automakers can ship AI cockpit features, with independent policy and evidence on every update. |

Narrator copy: 86 words (the overlay names the Bot in full: AIDV Product Engineer). Sound: a low ambient pad ducked under speech, soft whooshes at the five chapter cuts and short ticks on each evidence step.

## Evidence behind each shot

| Shot | Source |
| --- | --- |
| Cold open | Raw `adb screenrecord` take of the driver display on the `dart-aaos-m2` Outpost: `botopia` Host B, `a2uid` with `--admit-bind-state`, drive sent by `safety_signal_sim.py` (mask 511) plus `cmd car_service emulate-driving-state drive` |
| Mission thread, Bot sidebar, Outposts page, Mac mini run | Window-only Chrome recordings of the signed-in Devin web app and a desktop recording, made on the `dart-aaos-m2` Outpost (no settings changed, no secrets in frame) |
| DICE route, appointment, charging and spoken answer | AAOS emulator recording of cached DICE turns with DICE TTS |
| NUL request and replies | `assurance/challenge/results/nul-replay/tcp-before.json` and `tcp-candidate.json` in `a2ui-qnx` |
| `FAIL: 13 tests, 2 failures` / `PASS: 13 tests, 0 failures` | `tests/test_bounded_json` from PR #25, re-run on 2026-12-14 against the pre-fix commit 6d4d6c6 and the fixed commit 9abd616 |
| Fix lines and independent review | `a2ui-qnx` PR #25 (diff and the approving review) |
| ConciergeBench screenshots and 9 → 2 of 72 (63 → 70 attempts with no recorded mismatch) | Native comparison gallery from PR #123 (case 02-5); see that PR for the daemon-build limitation |
| Defect list and the hardening fix | `a2ui-qnx` assurance report; PRs #20, #25, #40 and `aaos-car-libs` #113 |
| 113 scenarios, 603 assertions, 0 observed fail-opens | Sealed T3 verdict (`a2ui-qnx` #24, #25) |
| QNX equivalence line | Recorded native QNX log from the QNX Outpost (QEMU) |
