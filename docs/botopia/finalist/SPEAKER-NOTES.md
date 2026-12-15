# DICE — speaker notes

The deck follows the film in chronological order. Film narration is in the PPTX notes, not on the slides. A cue spanning a cut appears in both adjacent scenes.

## Film scene index

| Deck slide | Chapter | Scene | Film time | Reference frame |
| ---: | --- | --- | --- | --- |
| 1 | Cover | DICE | 0:00–0:04 | [0:02](media/frames/01-cover.png) |
| 2 | 01 · Problem | From fixed menus to a generative concierge | 0:04–0:09.800 | [0:07](media/frames/problem-menus.png) |
| 3 | 01 · Problem | What can the driver see and do? | 0:09.800–0:16.900 | [0:13](media/frames/problem-permissions.png) |
| 4 | 01 · Problem | Reuse safeguards across experiences | 0:16.900–0:23 | [0:20](media/frames/problem-safeguards.png) |
| 5 | 02 · Solution | Mission handoff | 0:23–0:29 | [0:26](media/frames/02-mission.png) |
| 6 | 02 · Solution | Architecture | 0:29–0:43 | [0:36](media/frames/03-architecture.png) |
| 7 | 03 · Demo | Native generation · parked | 0:43–0:46 | [0:44.500](media/frames/generation-parked.png) |
| 8 | 03 · Demo | Native generation · moving | 0:46–0:49 | [0:47](media/frames/08-generation.png) |
| 9 | 03 · Demo | Cached cockpit · parked | 0:49–0:55.067 | [0:50.500](media/frames/04-cockpit.png) |
| 10 | 03 · Demo | Cached cockpit · driving | 0:55.067–1:02 | [0:59](media/frames/cockpit-moving.png) |
| 11 | 03 · Demo | Previous approval rejected | 1:02–1:09 | [1:05](media/frames/09-refusal.png) |
| 12 | 04 · ConciergeBench | Benchmark matrix | 1:09–1:22 | [1:16](media/frames/06-metrics.png) |
| 13 | 05 · Outcomes | Four defects and their impact | 1:22–1:26.400 | [1:24](media/frames/05-devin-challenge.png) |
| 14 | 05 · Outcomes | Hidden doesn't mean disabled | 1:26.400–1:31 | [1:28](media/frames/hardening.png) |
| 15 | 05 · Outcomes | A working concierge. Reusable safeguards. | 1:31–1:41 | [1:36](media/frames/outcome-summary.png) |
| 16 | Close | Probabilistic UI. Deterministic Policy. | 1:41–1:45 | [1:43](media/frames/07-close.png) |

## Film narration

### 1. DICE (0:00–0:04)

(No spoken narration in this scene.)

### 2. From fixed menus to a generative concierge (0:04–0:09.800)

Generative AI can free the car

concierge from predefined screens.

### 3. What can the driver see and do? (0:09.800–0:16.900)

But automakers need to control what drivers can

see and do, regardless of what AI generates.

### 4. Reuse safeguards across experiences (0:16.900–0:23)

Without reusable safeguards, every new experience

creates another engineering and validation burden.

### 5. Mission handoff (0:23–0:29)

Dartbot, our Devin Chief of Staff,

delegated the mission to the Product Engineer.

### 6. Architecture (0:29–0:43)

The result is DICE.

AI composes native interfaces,

while Dart's independent policy

runtime determines what's permissible.

Continuous Assurance evaluates the

intelligence and safeguards as they evolve.

### 7. Native generation · parked (0:43–0:46)

Here's that separation in action.

### 8. Native generation · moving (0:46–0:49)

(No spoken narration in this scene.)

### 9. Cached cockpit · parked (0:49–0:55.067)

While parked, DICE presents

entertainment and charging options.

Start driving, and playback stops. [cue spans the scene cut]

### 10. Cached cockpit · driving (0:55.067–1:02)

Start driving, and playback stops. [cue spans the scene cut]

Useful information remains.

### 11. Previous approval rejected (1:02–1:09)

The previous approval is rejected.

### 12. Benchmark matrix (1:09–1:22)

But different models behave differently.

The Product Engineer built ConciergeBench to

evaluate them against shared automotive requirements.

### 13. Four defects and their impact (1:22–1:26.400)

Devin found defects,

delegated fixes and independently verified them. [cue spans the scene cut]

### 14. Hidden doesn't mean disabled (1:26.400–1:31)

delegated fixes and independently verified them. [cue spans the scene cut]

### 15. A working concierge. Reusable safeguards. (1:31–1:41)

Dartbot delivered a working concierge

prototype and reusable infrastructure for

introducing new automotive experiences.

### 16. Probabilistic UI. Deterministic Policy. (1:41–1:45)

Probabilistic UI. Deterministic Policy.

## Three-minute presenter script

For the timed talk, keep these nine deck slides in this order. Use the remaining scenes for Q&A or editing. This script is separate from the film narration in the PPTX. Estimates use 130 words/minute and exclude navigation; rehearse with a stopwatch.

| Deck slide | Stage slot | Words | Estimated speaking time |
| --- | --- | ---: | ---: |
| 1. DICE | 0:00–0:06 | 13 | 6.0s |
| 2. Set the context | 0:06–0:15 | 19 | 8.8s |
| 5. The mission | 0:15–0:45 | 57 | 26.3s |
| 6. Probabilistic UI. Deterministic policy. | 0:45–0:58 | 26 | 12.0s |
| 9. The cockpit | 0:58–1:30 | 55 | 25.4s |
| 12. ConciergeBench | 1:30–1:45 | 30 | 13.8s |
| 13. Devin challenged its own work | 1:45–2:25 | 72 | 33.2s |
| 15. Reuse the safeguards | 2:25–2:52 | 48 | 22.2s |
| 16. Close | 2:52–3:00 | 12 | 5.5s |
| **Total** | **3:00 ceiling** | **332** | **153.2s** |

### 1. DICE

0:00–0:06 · 13 words · 6.0s estimated

AI can generate almost any interface. In a moving vehicle, that’s the problem.

**Cue (not spoken):** Open on the cover, then show the Problem comparison at 0:06.

**Evidence / qualifiers (not spoken):** Cover and brand marks from the final 105-second cut at 777ba9c4 (https://github.com/dart-technologies/aaos-car-libs/pull/120); Devin otter plushie photo via Cognition, supplied by Mike.

### 2. Set the context

0:06–0:15 · 19 words · 8.8s estimated

We asked our Devin Product Engineer to build a generative car concierge without giving the model authority over policy.

**Cue (not spoken):** Use the fixed-menu comparison, then advance directly to the mission at 0:15.

**Evidence / qualifiers (not spoken):** Fixed menu tiles are conceptual. The parked screen is the native AAOS emulator baseline for case 03-4, with simulated vehicle state.

### 5. The mission

0:15–0:45 · 57 words · 26.3s estimated

Dartbot, our Devin Chief of Staff, took Mike’s mission and delegated it to the AIDV Product Engineer. Here’s the actual handoff. The Product Engineer broke up the work, assigned implementation and testing, and sent the results for independent verification. The submission snapshot counted fifty-six delegated sessions, including sub-delegations. That’s a count of sessions, not of finished tasks.

**Cue (not spoken):** At 0:15 show the submission frame, then, if cleared, https://app.devin.ai/sessions/fe13716444dd46a49816f77ebff78b6c and https://app.devin.ai/sessions/8ba458beec4a44929edbef07077089ca. Show creation and handoff only; return by 0:45. If tabs are unavailable, stay on the frame or play the optional six-second silent clip.

**Evidence / qualifiers (not spoken):** The final film uses two authentic Devin excerpts: the forwarded creation request and a separate setup acknowledgment, which confirms receipt, not delivery. Dec 11, 17:31:35 UTC: Mike’s execution order; 17:32:09: Dartbot creates Product Engineer; 17:32:58: Dartbot forwards the mission. Dec 14 16:10 UTC submission snapshot: 49 direct + 7 sub-delegated descendants = 56; 4 exited early and 6 were still running. The later Dec 15 API listing of 50 direct children includes this deck session and is a different measurement.

### 6. Probabilistic UI. Deterministic policy.

0:45–0:58 · 26 words · 12.0s estimated

The model composes an interface from approved components. The independent policy runtime takes trusted vehicle state and decides what the native Android Automotive host can show.

**Cue (not spoken):** Point to the state path entering policy, not the model. Advance at 0:58.

**Evidence / qualifiers (not spoken):** Integrated demo: portable Linux policy runtime. Validation: JVM, Linux, AAOS emulator, native QNX binaries in QEMU only. No vehicle validation or certification. The assurance workflow had zero manual execution steps; direction, setup, and approvals remained human. The release gate re-checks recorded committed evidence; passing it is not a fresh execution of the tests.

### 9. The cockpit

0:58–1:30 · 55 words · 25.4s estimated

Picture a charging stop. In this recorded emulator chapter, while parked, you can see charging options and play video. When we simulate driving, playback stops and the charger summary stays. In a separate runtime probe, replaying the old parked approval is rejected because the vehicle state has changed. Those are policy decisions, not model decisions.

**Cue (not spoken):** At 0:58 start the silent cockpit-and-refusal.mp4 under narration. Follow parked → driving → refusal in the clip. If playback fails, keep the parked slide and narrate the other beats; pre-open the driving and refusal reference images locally for a visual fallback. Advance at 1:30.

**Evidence / qualifiers (not spoken):** Parked frame from 0:50.5 in the final cut. Cached host-owned AAOS chapter, not live generation; live Muse generation (case 03-4) is a separate recorded result at 0:43–0:49. Vehicle motion was simulated. Integrated demo used the portable Linux policy runtime; native QNX was tested separately in QEMU. The stale-approval refusal (superseded-state) is a separate frozen portable Linux probe. Big Buck Bunny © Blender Foundation, CC BY 3.0 (https://creativecommons.org/licenses/by/3.0/).

### 12. ConciergeBench

1:30–1:45 · 30 words · 13.8s estimated

ConciergeBench ran nine configurations through six hundred forty-eight attempts on shared development cases. The clock included transport and serving. These are proposals, not unsafe screens. This isn't a universal ranking.

**Cue (not spoken):** Point to the headline, not individual rows. Advance at 1:45.

**Evidence / qualifiers (not spoken):** Archive: https://github.com/dart-technologies/a2ui-qnx/pull/44 at 7b1a2d8 (private). Nine configurations × 72 attempts across seven vendors: Meta, Google, Cognition, Anthropic, xAI, NVIDIA, OpenAI. Mixed grading: Haiku, Grok and Nemotron v2.3; other lanes v2.2. Ten-second gateway deadline includes serving, transport and CLI startup where applicable; separate 25-second SWE-2.1 Max lane, replicates and injected timeout control excluded. The final matrix shows conditional average over successful responses to one decimal, not pooled passed checks; timeouts lower completion counts but do not get scores. Terra and Grok tie at 99.2, ordered on 72 versus 63 live responses. Sonnet Low: nine hard gates, separately 17/26 restricted responses with forbidden UI proposals. Grok Low: nine of 72 deadline failures, all parked; 5.45-second median for live responses, not timeouts. Nemotron: four live responses, insufficient for quality/latency conclusions. Hard gates (e.g. length cap or unsupported action claims), transport/deadline failures and proposal emissions are distinct. Not a certification. Separate earlier Muse-only AAOS comparison used five prompt configurations of one model.

### 13. Devin challenged its own work

1:45–2:25 · 72 words · 33.2s estimated

Assurance found defects even after the demo worked. First, QNX ignored the supplied tag in unbound mode. Devin made a mismatched tag fail admission, and a separate agent verified it. Second, Android accepted malformed children or coerced them into identifiers. Devin made those shapes fail closed; assurance verified that too. The sealed challenge separately found the null-byte parsing defect. Three fixes went into the competition build. The hidden-button fix was separate hardening.

**Cue (not spoken):** 1:45–2:05: indicate the first row, then show https://app.devin.ai/sessions/13c38f259edc4f1284e6680ed9d6738e. 2:05–2:25: indicate the second row and show https://app.devin.ai/sessions/0650814a62d34dc8889e63d9f80a75a1. If tabs are unavailable, narrate from the four-defect overview. Keep the fourth row separate from the candidate.

**Evidence / qualifiers (not spoken):** Discovery: https://app.devin.ai/sessions/9a5028128f6340438fbcd82838eb6e13, Dec 12 17:53:53 UTC. QNX: diagnosis 17:55:31 → independent review 18:05:36 → merge 18:07:11 (https://github.com/dart-technologies/a2ui-qnx/pull/20); PR originally noted native verification pending; later independent assurance records QNX in QEMU. AAOS: dispatched 17:54:20 → PR at 18:07:13 → independent verification 18:11:15 → merge 18:15:34 (https://github.com/dart-technologies/aaos-car-libs/pull/113). QNX #25 (raw NUL parser) was the other competition fix, identified by the sealed challenge; the other two came from frozen assurance suites. Each competition fix was verified by an agent other than its author. Separate hardening fix was QNX #40 (not #37); human-reported QNX #39 and grader/process changes were excluded. The hidden-button finding was daemon-side and did not verify renderer touch handling or execute a physical action.

### 15. Reuse the safeguards

2:25–2:52 · 48 words · 22.2s estimated

Today the evidence is from emulators, not vehicles. We’d start with parked onboarding and feature discovery. Then we’d seek one design partner, one program, and a controlled pilot. We’d measure task completion, integration time, and policy regressions.

The Bot delivered a concierge prototype, reusable policy, and automated assurance.

**Cue (not spoken):** Show the outcome summary through the proposed pilot, then advance to the close at 2:52.

**Evidence / qualifiers (not spoken):** 56 sessions = 49 direct + 7 sub-delegated in the Dec 14 16:10 UTC snapshot, including early exits and in-progress sessions. 4 defects = 3 competition fixes + 1 separate hardening fix. Zero manual steps applies only to assurance execution; humans directed, set up and approved work. The chart is 553 live responses in 648 attempts, not 553 successful or safe UI outcomes. The QNX test was separate in QEMU.

All customer and product steps are proposed; no OEM commitment, DICE deployment, real-vehicle validation, ASIL determination, or certification. Before road use: target vehicle signals, distraction and integration validation, OEM cybersecurity, functional safety and homologation. Pilot: agree thresholds up front; compare task completion, deadline response, integration time and blocking-policy regressions against the fixed-screen baseline. Expansion depends on evidence. [VERIFY] Mike: only add Dart production distribution after obtaining an approved public source. [VERIFY] No consumption figures or comparable human effort baseline published. Compare implementation, review, setup, reruns and tooling at the same scope/quality; sum person-hours rather than multiplying by parallel calendar time.

### 16. Close

2:52–3:00 · 12 words · 5.5s estimated

AI proposes. The vehicle decides. Devin continuously improves the engineering behind both.

**Cue (not spoken):** Stay on the close card and stop by 3:00.

**Evidence / qualifiers (not spoken):** The closing cabin and bezel are editorial, not physical vehicle footage; the displayed cockpit is a parked baseline AAOS emulator capture.

### 8. Same intent, different vehicle state

Q&A · 46 words · 21.2s estimated

This is the separate live-generation recording. The same charger question goes through the gateway, policy runtime, and native host. You see a richer parked response and a brief moving summary. The motion is simulated; this isn’t the cached video-playback chapter or evidence from a real vehicle.

**Cue (not spoken):** Show for questions about live model generation versus the recorded cockpit sequence.

**Evidence / qualifiers (not spoken):** ConciergeBench case 03-4, baseline-column native AAOS emulator captures from aaos-car-libs PR #123. This frame is the simulated moving result; the preceding parked result appears at 0:43–0:46. Earlier live Muse comparison, separate from the nine-configuration benchmark. Neither result had a recorded mismatch for this case; not a general guarantee.

### 11. Old approval, new vehicle state

Q&A · 44 words · 20.3s estimated

The frozen runtime allowed an approval while parked. Once the simulated state changed to driving, that old approval was rejected. It’s an actual portable Linux probe, separate from the cockpit recording. The native QNX runtime was verified separately in QEMU, not in a vehicle.

**Cue (not spoken):** Show for replay questions or as the cockpit fallback. Do not run the probe live.

**Evidence / qualifiers (not spoken):** Frozen probe recorded allow → superseded-state. This is one tested decision with simulated signals, not real-vehicle validation or safety certification.
