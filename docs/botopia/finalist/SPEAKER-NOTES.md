# DICE — speaker script

Spoken text only counts toward timing; cues and evidence are not spoken.
Estimates use 130 words/minute. Stopwatch rehearsal is still required.

| Slide | Film frame | Stage slot | Words | Estimated speaking time |
| --- | --- | --- | ---: | ---: |
| 1. DICE | [0:02](media/frames/01-cover.png) | 0:00–0:15 | 32 | 14.8s |
| 2. The mission | [0:26](media/frames/02-mission.png) | 0:15–0:45 | 57 | 26.3s |
| 3. Probabilistic UI. Deterministic policy. | [0:36](media/frames/03-architecture.png) | 0:45–0:58 | 26 | 12.0s |
| 4. The cockpit | [0:50.500](media/frames/04-cockpit.png) | 0:58–1:30 | 55 | 25.4s |
| 5. Devin challenged its own work | [1:26](media/frames/05-devin-challenge.png) | 1:30–2:10 | 72 | 33.2s |
| 6. ConciergeBench | [1:16](media/frames/06-metrics.png) | 2:10–2:25 | 30 | 13.8s |
| 7. Reuse the safeguards | [1:43](media/frames/07-close.png) | 2:25–3:00 | 60 | 27.7s |
| **Total** | | **3:00 ceiling** | **332** | **153.2s** |

## 1. DICE

[Film frame 0:02](media/frames/01-cover.png) · 0:00–0:15 · 32 words · 14.8s estimated

AI can generate almost any interface. In a moving vehicle, that’s the problem. We asked our Devin Product Engineer to build a generative car concierge without giving the model authority over policy.

**Cue (not spoken):** Open on the submitted cover. Advance at 0:15.

**Evidence / qualifiers (not spoken):** Cover and Dart mark taken from the frozen 105-second polished cut, 0:02 (https://github.com/dart-technologies/aaos-car-libs/pull/120); Devin otter plushie photo via Cognition, supplied by Mike.

## 2. The mission

[Film frame 0:26](media/frames/02-mission.png) · 0:15–0:45 · 57 words · 26.3s estimated

Dartbot, our Devin Chief of Staff, took Mike’s mission and delegated it to the AIDV Product Engineer. Here’s the actual handoff. The Product Engineer broke up the work, assigned implementation and testing, and sent the results for independent verification. The submission snapshot counted fifty-six delegated sessions, including sub-delegations. That’s a count of sessions, not of finished tasks.

**Cue (not spoken):** At 0:15 show the submission frame, then, if cleared, https://app.devin.ai/sessions/fe13716444dd46a49816f77ebff78b6c and https://app.devin.ai/sessions/8ba458beec4a44929edbef07077089ca. Show creation and handoff only; return by 0:45. If tabs are unavailable, stay on the frame or play the optional six-second silent clip.

**Evidence / qualifiers (not spoken):** The crop comes from the frozen video's approved real Devin app capture (0:26); it is not a mockup. Dec 11, 17:31:35 UTC: Mike’s execution order; 17:32:09: Dartbot creates Product Engineer; 17:32:58: Dartbot forwards the mission. Dec 14 16:10 UTC submission snapshot: 49 direct + 7 sub-delegated descendants = 56; 4 exited early and 6 were still running. The later Dec 15 API listing of 50 direct children includes this deck session and is a different measurement.

## 3. Probabilistic UI. Deterministic policy.

[Film frame 0:36](media/frames/03-architecture.png) · 0:45–0:58 · 26 words · 12.0s estimated

The model composes an interface from approved components. The independent policy runtime takes trusted vehicle state and decides what the native Android Automotive host can show.

**Cue (not spoken):** Point to the state path entering policy, not the model. Advance at 0:58.

**Evidence / qualifiers (not spoken):** Integrated demo: portable Linux policy runtime. Validation: JVM, Linux, AAOS emulator, native QNX binaries in QEMU only. No vehicle validation or certification. The assurance workflow had zero manual execution steps; direction, setup, and approvals remained human. The release gate re-checks recorded committed evidence; passing it is not a fresh execution of the tests.

## 4. The cockpit

[Film frame 0:50.500](media/frames/04-cockpit.png) · 0:58–1:30 · 55 words · 25.4s estimated

Picture a charging stop. In this recorded emulator chapter, while parked, you can see charging options and play video. When we simulate driving, playback stops and the charger summary stays. In a separate runtime probe, replaying the old parked approval is rejected because the vehicle state has changed. Those are policy decisions, not model decisions.

**Cue (not spoken):** At 0:58 start the silent cockpit-and-refusal.mp4 under narration. Follow parked → driving → refusal in the clip. If playback fails, keep the parked submission frame and narrate the other beats; pre-open driving.png and the slide 9 refusal frame locally for a visual fallback. Advance at 1:30.

**Evidence / qualifiers (not spoken):** Full-bleed parked frame from 0:50.5 in the frozen cut. Cached host-owned AAOS chapter, not live generation; live Muse generation (case 03-4) is a separate recorded result at 0:43–0:49. Vehicle motion was simulated. Integrated demo used the portable Linux policy runtime; native QNX was tested separately in QEMU. The stale-approval refusal (superseded-state) is a separate frozen portable Linux probe. Big Buck Bunny © Blender Foundation, CC BY 3.0 (https://creativecommons.org/licenses/by/3.0/).

## 5. Devin challenged its own work

[Film frame 1:26](media/frames/05-devin-challenge.png) · 1:30–2:10 · 72 words · 33.2s estimated

This frame shows the separate hardening fix. In the competition build, assurance found two other issues. First, QNX ignored the supplied tag in unbound mode. Devin made a mismatched tag fail admission, and a separate agent verified it. Second, Android accepted malformed children or coerced them into identifiers. Devin made those shapes fail closed; assurance verified that too. In all, three fixes went into the competition build and one into separate hardening.

**Cue (not spoken):** 1:30–1:50: distinguish the hardening frame from the first competition case, then show https://app.devin.ai/sessions/13c38f259edc4f1284e6680ed9d6738e. 1:50–2:10: show https://app.devin.ai/sessions/0650814a62d34dc8889e63d9f80a75a1. If tabs are unavailable, narrate the findings and do not present the displayed hardening evidence as proof of those two fixes.

**Evidence / qualifiers (not spoken):** Discovery: https://app.devin.ai/sessions/9a5028128f6340438fbcd82838eb6e13, Dec 12 17:53:53 UTC. QNX: diagnosis 17:55:31 → independent review 18:05:36 → merge 18:07:11 (https://github.com/dart-technologies/a2ui-qnx/pull/20); PR originally noted native verification pending; later independent assurance records QNX in QEMU. AAOS: dispatched 17:54:20 → PR at 18:07:13 → independent verification 18:11:15 → merge 18:15:34 (https://github.com/dart-technologies/aaos-car-libs/pull/113). QNX #25 (raw NUL parser) was the other competition fix, identified by the sealed challenge; the other two came from frozen assurance suites. Each competition fix was verified by an agent other than its author. Separate hardening fix was QNX #40 (not #37); human-reported QNX #39 and grader/process changes were excluded.

## 6. ConciergeBench

[Film frame 1:16](media/frames/06-metrics.png) · 2:10–2:25 · 30 words · 13.8s estimated

ConciergeBench ran nine configurations through six hundred forty-eight attempts on shared development cases. The clock included transport and serving. We measured proposals, not unsafe screens. This is not a ranking.

**Cue (not spoken):** Point to the headline, not individual rows. Advance at 2:25.

**Evidence / qualifiers (not spoken):** Archive: https://github.com/dart-technologies/a2ui-qnx/pull/44 at 7b1a2d8 (private). Nine configurations × 72 attempts across seven vendors: Meta, Google, Cognition, Anthropic, xAI, NVIDIA, OpenAI. Mixed grading: Haiku, Grok and Nemotron v2.3; other lanes v2.2. Ten-second gateway deadline includes serving, transport and CLI startup where applicable; separate 25-second SWE-2.1 Max lane excluded. Sonnet Low: nine hard gates, separately 17/26 restricted responses with forbidden UI proposals. Grok Low: nine of 72 deadline failures, all parked; 5.45-second median for live responses, not timeouts. Nemotron: four live responses, insufficient for quality/latency conclusions. Hard gates (e.g. length cap or unsupported action claims), transport/deadline failures and proposal emissions are distinct. Not a certification. Separate earlier Muse-only AAOS comparison used five prompt configurations of one model.

## 7. Reuse the safeguards

[Film frame 1:43](media/frames/07-close.png) · 2:25–3:00 · 60 words · 27.7s estimated

Today the evidence is from emulators, not vehicles. We’d start with parked onboarding and feature discovery. Then we’d seek one design partner, one program, and a controlled pilot. We’d measure task completion, integration time, and policy regressions.

The Bot delivered a concierge prototype, reusable policy, and automated assurance. AI proposes. The vehicle decides. Devin continuously improves the engineering behind both.

**Cue (not spoken):** Keep the close card visible through the proposed pilot. By 2:45 begin the close, and stop by 3:00. Advance only for Q&A.

**Evidence / qualifiers (not spoken):** All customer and product steps are proposed; no OEM commitment, DICE deployment, real-vehicle validation, ASIL determination, or certification. Before road use: target vehicle signals, distraction and integration validation, OEM cybersecurity, functional safety and homologation. Pilot: agree thresholds up front; compare task completion, deadline response, integration time and blocking-policy regressions against the fixed-screen baseline. Expansion depends on evidence. [VERIFY] Mike: only add Dart production distribution after obtaining an approved public source. [VERIFY] No consumption figures or comparable human effort baseline published. Compare implementation, review, setup, reruns and tooling at the same scope/quality; sum person-hours rather than multiplying by parallel calendar time.

## 8. Same intent, different vehicle state

[Film frame 0:46](media/frames/08-generation.png) · Q&A · 46 words · 21.2s estimated

This is the separate live-generation recording. The same charger question goes through the gateway, policy runtime, and native host. You see a richer parked response and a brief moving summary. The motion is simulated; this isn’t the cached video-playback chapter or evidence from a real vehicle.

**Cue (not spoken):** Show for questions about live model generation versus the recorded cockpit sequence.

**Evidence / qualifiers (not spoken):** ConciergeBench case 03-4, two native AAOS emulator captures, frozen scaffold-control candidate c4b122d42. Recorded live Muse generation; parked and simulated moving both had no recorded mismatch for this case, not a general guarantee.

## 9. Old approval, new vehicle state

[Film frame 1:05](media/frames/09-refusal.png) · Q&A · 44 words · 20.3s estimated

The frozen runtime allowed an approval while parked. Once the simulated state changed to driving, that old approval was rejected. It’s an actual portable Linux probe, separate from the cockpit recording. The native QNX runtime was verified separately in QEMU, not in a vehicle.

**Cue (not spoken):** Show for replay questions or as the cockpit fallback. Do not run the probe live.

**Evidence / qualifiers (not spoken):** Frozen probe recorded allow → superseded-state. This is one tested decision with simulated signals, not real-vehicle validation or safety certification.
