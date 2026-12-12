# BOTOPIA DICE — AAOS release and submission packet

**Candidate:** `botopia-rc.1` (tagged on AAOS at `b73411b` and QNX at `241a4a6`; no GitHub release). AAOS snapshot: [`cad8f2f52d108f0e45ae26c813c6b81fe12a7c99`](https://github.com/dart-technologies/aaos-car-libs/commit/cad8f2f52d108f0e45ae26c813c6b81fe12a7c99); policy snapshot: [`466979136fdfb569356b036161014712edb88fb3`](https://github.com/dart-technologies/a2ui-qnx/commit/466979136fdfb569356b036161014712edb88fb3). No external submission. DICE replaces Winter Commute as the submission story; the [older transaction report](../BOTOPIA-INTEGRATED-TRANSACTION.md) remains historical.

## Implementation delta

The original AAOS vector pin [`8c6b4c2`](https://github.com/dart-technologies/aaos-car-libs/commit/8c6b4c2336d2c7235ecec9d59706f8419c899b6b) and actual AAOS branch baseline [`22a13c3e`](https://github.com/dart-technologies/aaos-car-libs/commit/22a13c3e8e7a2b0631485a11776ef19570ceaaef) distinguish prior Dart work from BOTOPIA. The A2UI model, native Host B/car-ui-lib, per-display UXR, agent/gateway scaffold and conformance data already existed. The QNX baseline [`786f8864`](https://github.com/dart-technologies/a2ui-qnx/commit/786f8864d4dba689b181ab84c67b1335fd06c6c0) already had the policy engine, framed transport and native seams.

BOTOPIA added the fail-closed Host B policy client, bound-admission hardening in the policy daemon, and separate simulated safety signals. DICE adds the contextual catalog chapters, cached voice turns, optional bounded live gateway responses, simulated checkout with fresh authorization on tap and confirmation, parked media, and explicit updating vs. unavailable states. Navigation, payment, booking and charger operation are not live services.

## Three-minute demo

Stage Host B with `a2uid-linux --admit-bind-state` and the separate operator signal simulator. Run the [cached voice setup](dice-live-voice.md); without a live model, `plan`, `park`, and `charge` play the three read-only narrative beats. For interactive controls, use the local case picker, not the read-only voice projection.

| Time | Show |
| --- | --- |
| 0:00–0:55 | **Route map:** cached `plan`, Hudson Yards → Queens Center; direct 35 min vs. +8 min diner detour. Show the illustration and comparison; no live navigation. |
| 0:55–1:55 | **Samsung booking:** cached `park`, Entrance B and the 6:30 PM preview. Open `dice-chapter-arrival`, tap Reserve & checkout parked, then switch to drive while confirmation is open. The dialog closes and checkout is unavailable; cut to the recorded policy `CONFIRM → REFUSE → CONFIRM` through repark. No payment or real booking. |
| 1:55–3:00 | **Parked video, then EV charging:** use `dice-chapter-charge` to play the bundled clip while parked; motion stops playback. With the car parked, show the charger list and target slider and play cached `charge` (0.4 mi, 25 min to 80% preview). No charging command is issued. |

## Continuous assurance

- [Cached DICE voice take](https://app.devin.ai/attachments/ddf5db59-89f8-497e-830e-7d85419e23ce/dice-voice-three-chapters-v2.mp4) (Devin attachment; sign-in required). This recording is separate from automated policy evidence.
- [AAOS snapshot CI](https://github.com/dart-technologies/aaos-car-libs/actions/runs/48923660221) passed. Its [JVM gate](https://github.com/dart-technologies/aaos-car-libs/actions/runs/48923660221/job/150468719485) reported 13 suites, 1,027 tests and 207 Host B tests.
- [AAOS #107](https://github.com/dart-technologies/aaos-car-libs/pull/107) records emulator chapter, checkout and motion checks. The [QNX #16 chapter record](https://github.com/dart-technologies/a2ui-qnx/blob/466979136fdfb569356b036161014712edb88fb3/docs/botopia-qnx-equiv-dice-chapters-record.json) shows 30 matching policy cases on Linux framed TCP, QNX channel and `/dev/a2ui`, not AAOS UI or media playback on QNX.
- See the [joint evidence index](https://github.com/dart-technologies/a2ui-qnx/blob/botopia/docs/BOTOPIA-ASSURANCE-EVIDENCE.md) for per-PR CI and the native reproduction command. This package makes no ASIL or certification claim.

## Reproduce

On the staged AAOS Outpost (JDK 21, SDK and AVD, warm Gradle/Robolectric caches), run the baseline in one command from the repository root. The device leg checks existing UXR and is not a DICE recording:

```zsh
scripts/botopia-aaos-baseline.sh "$HOME/botopia-dice-aaos" --device
```

With the gateway, debug Host B, policy daemon and simulated parked state staged, run the three cached beats in order (use [the runbook](dice-live-voice.md) to prepare audio first):

```sh
for beat in plan park charge; do scripts/dice-voice.py --mode cached beat "$beat" || exit; done
```
