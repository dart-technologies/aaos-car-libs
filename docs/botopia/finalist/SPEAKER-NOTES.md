# DICE — speaker script

Spoken text only counts toward timing; cues and evidence are not spoken.
Estimates use 130 words/minute. Stopwatch rehearsal is still required.

| Slide | Stage slot | Words | Estimated speaking time |
| --- | --- | ---: | ---: |
| 1. DICE | 0:00–0:15 | 32 | 14.8s |
| 2. The mission | 0:15–0:45 | 57 | 26.3s |
| 3. The cockpit | 0:45–1:30 | 87 | 40.2s |
| 4. Devin challenged its own work | 1:30–2:10 | 76 | 35.1s |
| 5. Reuse the safeguards | 2:10–3:00 | 99 | 45.7s |
| **Total** | **3:00 ceiling** | **351** | **162.0s** |

## 1. DICE

0:00–0:15 · 32 words · 14.8s estimated

AI can generate almost any interface. In a moving vehicle, that’s the problem. We asked our Devin Product Engineer to build a generative car concierge without giving the model authority over policy.

**Cue (not spoken):** Open on the submitted cover. Advance at 0:15.

**Evidence / qualifiers (not spoken):** Cover and Dart mark taken from the frozen 105-second polished cut, 0:02 (https://github.com/dart-technologies/aaos-car-libs/pull/120); Devin otter plushie photo via Cognition, supplied by Mike.

## 2. The mission

0:15–0:45 · 57 words · 26.3s estimated

Dartbot, our Devin Chief of Staff, took Mike’s mission and delegated it to the AIDV Product Engineer. Here’s the actual handoff. The Product Engineer broke up the work, assigned implementation and testing, and sent the results for independent verification. The submission snapshot counted fifty-six delegated sessions, including sub-delegations. That’s a count of sessions, not of finished tasks.

**Cue (not spoken):** At 0:15 show the original crop, then, if cleared, https://app.devin.ai/sessions/fe13716444dd46a49816f77ebff78b6c and https://app.devin.ai/sessions/8ba458beec4a44929edbef07077089ca. Show creation and handoff only; return by 0:45. If tabs are unavailable, stay with the authentic crop or play the optional six-second silent clip.

**Evidence / qualifiers (not spoken):** The crop comes from the frozen video's approved real Devin app capture (0:26); it is not a mockup. Dec 11, 17:31:35 UTC: Mike’s execution order; 17:32:09: Dartbot creates Product Engineer; 17:32:58: Dartbot forwards the mission. Dec 14 16:10 UTC submission snapshot: 49 direct + 7 sub-delegated descendants = 56; 4 exited early and 6 were still running. The later Dec 15 API listing of 50 direct children includes this deck session and is a different measurement.

## 3. The cockpit

0:45–1:30 · 87 words · 40.2s estimated

Picture a charging stop. DICE can compose a native Android Automotive interface from approved components instead of choosing a predefined screen. In this recorded emulator chapter, while parked, you can see charging options and play video. When we simulate driving, playback stops and the charger summary stays. In a separate runtime probe, replaying the old parked approval is rejected because the vehicle state has changed. Those are policy decisions, not model decisions. DICE proposes the experience; the independent runtime decides what can appear and what can happen.

**Cue (not spoken):** At 0:45 start the silent cockpit-and-refusal.mp4 under narration. Follow parked → driving → refusal in the clip. If playback fails, keep the full-bleed parked still and narrate the other beats; pre-open driving.png and refusal.png locally for a visual fallback. Advance at 1:30.

**Evidence / qualifiers (not spoken):** Full-bleed parked frame from 0:50.5 in the frozen cut. Cached host-owned AAOS chapter, not live generation; live Muse generation (case 03-4) is a separate recorded result at 0:43–0:49. Vehicle motion was simulated. Integrated demo used the portable Linux policy runtime; native QNX was tested separately in QEMU. The stale-approval refusal (superseded-state) is a separate frozen portable Linux probe. Big Buck Bunny © Blender Foundation, CC BY 3.0 (https://creativecommons.org/licenses/by/3.0/).

## 4. Devin challenged its own work

1:30–2:10 · 76 words · 35.1s estimated

The demo worked, but the Bot kept testing. First, assurance caught that QNX ignored the supplied tag in unbound mode. Devin made a mismatched tag fail admission, and a separate agent verified the regression. Second, Android accepted malformed children as an empty layout or coerced them into identifiers. Devin made those shapes fail closed, and assurance verified that fix too. The submission counted three fixes in the competition build and one on a separate hardening branch.

**Cue (not spoken):** 1:30–1:50: open the reviewed QNX segment at https://app.devin.ai/sessions/13c38f259edc4f1284e6680ed9d6738e. 1:50–2:10: show the AAOS segment at https://app.devin.ai/sessions/0650814a62d34dc8889e63d9f80a75a1. If tabs are unavailable, narrate the findings on this slide; keep the PRs open offline or in approved tabs.

**Evidence / qualifiers (not spoken):** Discovery: https://app.devin.ai/sessions/9a5028128f6340438fbcd82838eb6e13, Dec 12 17:53:53 UTC. QNX: diagnosis 17:55:31 → independent review 18:05:36 → merge 18:07:11 (https://github.com/dart-technologies/a2ui-qnx/pull/20); PR originally noted native verification pending; later independent assurance records QNX in QEMU. AAOS: dispatched 17:54:20 → PR at 18:07:13 → independent verification 18:11:15 → merge 18:15:34 (https://github.com/dart-technologies/aaos-car-libs/pull/113). QNX #25 (raw NUL parser) was the other competition fix, identified by the sealed challenge; the other two came from frozen assurance suites. Each competition fix was verified by an agent other than its author. Separate hardening fix was QNX #40 (not #37); human-reported QNX #39 and grader/process changes were excluded.

## 5. Reuse the safeguards

2:10–3:00 · 99 words · 45.7s estimated

Today the evidence is from emulators, not vehicles. We would start with parked onboarding and feature discovery on an existing automotive platform. Then we’d seek one design partner, one program, and a controlled pilot with native integration and vehicle-specific validation. We’d measure task completion, integration time, and policy regressions. The opportunity is for automakers to reuse the policy runtime and assurance workflow instead of rebuilding safeguards for each new experience.

The Bot delivered a concierge prototype, reusable policy, and automated assurance. AI proposes. The vehicle decides. Devin continuously improves the engineering behind both. That’s the Dart and Devin thesis.

**Cue (not spoken):** Keep the close card visible throughout the roadmap. At 2:45, deliver the final paragraph. Stop by 3:00; advance only for Q&A.

**Evidence / qualifiers (not spoken):** All customer and product steps are proposed; no OEM commitment, DICE deployment, real-vehicle validation, ASIL determination, or certification. Before road use: target vehicle signals, distraction and integration validation, OEM cybersecurity, functional safety and homologation. Pilot: agree thresholds up front; compare task completion, deadline response, integration time and blocking-policy regressions against the fixed-screen baseline. Expansion to further features or programs depends on evidence. [VERIFY] Mike: only add Dart production distribution after obtaining an approved public source. [VERIFY] No consumption figures or comparable human effort baseline published. Compare implementation, review, setup, reruns and tooling at the same scope/quality; sum person-hours rather than multiplying by parallel calendar time. People defined mission, helped set up environment, gave direction and approvals; the zero metric applies only to manual execution of the reported assurance workflow.

## 6. ConciergeBench

Q&A · 44 words · 20.3s estimated

We tested nine configurations on shared development cases under one gateway deadline. Latency includes delivery overhead. Hard gates check mandatory constraints and are separate from forbidden UI counts. Those count proposals the policy blocks, not unsafe screens. This is development evidence, not a ranking.

**Cue (not spoken):** Use for model substitution and methodology questions.

**Evidence / qualifiers (not spoken):** Archive: https://github.com/dart-technologies/a2ui-qnx/pull/44 at 7b1a2d8 (private). Nine configurations × 72 attempts across seven vendors: Meta, Google, Cognition, Anthropic, xAI, NVIDIA, OpenAI. Mixed grading: Haiku, Grok and Nemotron v2.3; other lanes v2.2. Ten-second gateway deadline includes serving, transport and CLI startup where applicable; separate 25-second SWE-2.1 Max lane excluded. Sonnet Low: nine hard gates, separately 17/26 restricted responses with forbidden UI proposals. Grok Low: nine of 72 deadline failures, all parked; 5.45-second median for live responses, not timeouts. Nemotron: four live responses, insufficient for quality/latency conclusions. Hard gates (e.g. length cap or unsupported action claims), transport/deadline failures and proposal emissions are distinct. Not a certification. Separate earlier Muse-only AAOS comparison used five prompt configurations of one model.

## 7. Probabilistic UI. Deterministic policy.

Q&A · 45 words · 20.8s estimated

The model composes an A2UI proposal from the component catalog. The runtime takes trusted vehicle state independently and decides what to admit. The native Android Automotive host renders the allowed result. Continuous Assurance checks models and policy separately. Native QNX was tested separately in QEMU.

**Cue (not spoken):** Point to the state path entering policy, not the model. If asked about pilot, autonomy, safety limits or economics, use the Q&A prompts in the runbook.

**Evidence / qualifiers (not spoken):** Original diagram from the 0:36 video frame; cut removes only the lower scope note and caption. Integrated demo: portable Linux policy runtime. Validation: JVM, Linux, AAOS emulator, native QNX binaries in QEMU only. No claims of vehicle validation or certification. The assurance workflow had zero manual execution steps; direction, setup, and approvals remained human. The release gate re-checks recorded committed evidence; passing the gate is not a fresh execution of the tests.
