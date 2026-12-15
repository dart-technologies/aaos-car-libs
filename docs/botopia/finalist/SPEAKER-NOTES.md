# DICE — speaker script

Spoken text only counts toward timing; cues and evidence are not spoken.
Estimates use 130 words/minute. Stopwatch rehearsal is still required.

| Slide | Stage slot | Words | Estimated speaking time |
| --- | --- | ---: | ---: |
| 1. AI proposes. The vehicle decides. | 0:00–0:15 | 32 | 14.8s |
| 2. Meet the Bot | 0:15–0:45 | 57 | 26.3s |
| 3. DICE: The generative car concierge | 0:45–1:30 | 87 | 40.2s |
| 4. The Bot challenges its own work | 1:30–2:10 | 76 | 35.1s |
| 5. From emulator to real vehicles | 2:10–2:45 | 70 | 32.3s |
| 6. Mission delivered | 2:45–3:00 | 29 | 13.4s |
| **Total** | **3:00 ceiling** | **351** | **162.0s** |

## 1. AI proposes. The vehicle decides.

0:00–0:15 · 32 words · 14.8s estimated

AI can generate almost any interface. In a moving vehicle, that’s the problem. We asked our Devin Product Engineer to build a generative car concierge without giving the model authority over policy.

**Cue (not spoken):** Start on the cockpit still. Advance at 0:15.

**Evidence / qualifiers (not spoken):** Still from the frozen polished cut at 0:50.5; cached AAOS emulator chapter, not live generation or driving footage from a real vehicle.

## 2. Meet the Bot

0:15–0:45 · 57 words · 26.3s estimated

Dartbot, our Devin Chief of Staff, took Mike’s mission and delegated it to the AIDV Product Engineer. Here’s the actual handoff. The Product Engineer broke up the work, assigned implementation and testing, and sent the results for independent verification. The submission snapshot counted fifty-six delegated sessions, including sub-delegations. That’s a count of sessions, not of finished tasks.

**Cue (not spoken):** Pre-open https://app.devin.ai/sessions/fe13716444dd46a49816f77ebff78b6c and https://app.devin.ai/sessions/8ba458beec4a44929edbef07077089ca. Show mission → Bot creation → handoff → resulting work, then return by 0:45. If tabs are unavailable or unreviewed, stay on the real log timeline; optional silent submitted handoff cut is six seconds. Mike can replace the cards with cleared, cropped live screenshots.

**Evidence / qualifiers (not spoken):** Frozen submission snapshot: Dec 14 16:10 UTC, 49 direct + 7 sub-delegated descendants of AIDV Product Engineer; 4 exited early, 6 were still running. Do not recalculate from the later direct-only listing.

## 3. DICE: The generative car concierge

0:45–1:30 · 87 words · 40.2s estimated

Picture a charging stop. DICE can compose a native Android Automotive interface from approved components instead of choosing a predefined screen. In this recorded emulator chapter, while parked, you can see charging options and play video. When we simulate driving, playback stops and the charger summary stays. In a separate runtime probe, replaying the old parked approval is rejected because the vehicle state has changed. Those are policy decisions, not model decisions. DICE proposes the experience; the independent runtime decides what can appear and what can happen.

**Cue (not spoken):** 0:45 point to parked; 0:59 point to driving; 1:10 point to refusal. Optionally start the silent 20-second clip and narrate over it; do not wait for the clip to finish before speaking. Go to slide 4 at 1:30.

**Evidence / qualifiers (not spoken):** This cached host-owned charge chapter is separate from the recorded live Muse generation (case 03-4, 0:43–0:49 in the full cut). The drive transition uses simulated vehicle state; stale approval is a separate frozen Linux probe with verdict superseded-state. The integrated demo uses the portable Linux runtime; native QNX was tested separately in QEMU.

## 4. The Bot challenges its own work

1:30–2:10 · 76 words · 35.1s estimated

The demo worked, but the Bot kept testing. First, assurance caught that QNX ignored the supplied tag in unbound mode. Devin made a mismatched tag fail admission, and a separate agent verified the regression. Second, Android accepted malformed children as an empty layout or coerced them into identifiers. Devin made those shapes fail closed, and assurance verified that fix too. The submission counted three fixes in the competition build and one on a separate hardening branch.

**Cue (not spoken):** 1:30–1:50 QNX https://app.devin.ai/sessions/13c38f259edc4f1284e6680ed9d6738e; 1:50–2:10 AAOS https://app.devin.ai/sessions/0650814a62d34dc8889e63d9f80a75a1. Open at the pre-checked sections; do not scroll the full logs on stage. Fall back immediately to these log cards and the linked PRs. Mike can replace the cards with cleared, cropped live screenshots.

**Evidence / qualifiers (not spoken):** Discovery: https://app.devin.ai/sessions/9a5028128f6340438fbcd82838eb6e13. Shared timestamp is the assurance report. QNX merged 18:07:11: “Squash-merged PR #20 into botopia as d0cd497 after CI went 8/8 green.” AAOS merged 18:15:34: “Squash-merged PR #113 into botopia as 354fd4f10 after all checks passed.” QNX PR originally noted native QNX pending; later independent assurance report recorded QNX in QEMU. See Q&A 3 for all four and the excluded human-reported fix.

## 5. From emulator to real vehicles

2:10–2:45 · 70 words · 32.3s estimated

Today the evidence is from emulators, not vehicles. We would start with parked onboarding and feature discovery on an existing automotive platform. Then we’d seek one design partner, one program, and a controlled pilot with native integration and vehicle-specific validation. We’d measure task completion, integration time, and policy regressions. The opportunity is for automakers to reuse the policy runtime and assurance workflow instead of rebuilding safeguards for each new experience.

**Cue (not spoken):** Move left to right. Treat Crawl, Walk and Run as proposals. Advance at 2:45.

**Evidence / qualifiers (not spoken):** [VERIFY] Mike: add an approved public source before claiming Dart production distribution or naming a customer. This version omits the claim. The AAOS cockpit used the portable Linux runtime; QNX was tested separately in QEMU. No pilot commitment.

## 6. Mission delivered

2:45–3:00 · 29 words · 13.4s estimated

The Bot delivered a concierge prototype, reusable policy, and automated assurance. AI proposes. The vehicle decides. Devin continuously improves the engineering behind both. That’s the Dart and Devin thesis.

**Cue (not spoken):** Hold on the close. Stop speaking at or before 3:00. Advance to the appendix only for a question.

**Evidence / qualifiers (not spoken):** 56 = 49 direct + 7 sub-delegated descendants as of Dec 14 16:10 UTC, including 4 early exits and 6 still running. 648 = 9 × 72, mixed v2.2/v2.3, 10-second gateway deadline including transport and serving, separate 25-second lane excluded. 3 candidate fixes + 1 separate hardening fix; human-reported PR #39 excluded. Zero applies only to execution of the reported assurance workflow.

## 7. ConciergeBench

Q&A · 44 words · 20.3s estimated

We tested nine configurations on shared development cases under one gateway deadline. Latency includes delivery overhead. Hard gates check mandatory constraints and are separate from forbidden UI counts. Those count proposals the policy blocks, not unsafe screens. This is development evidence, not a ranking.

**Cue (not spoken):** Use for model substitution and methodology questions.

**Evidence / qualifiers (not spoken):** Vendors: Meta, Google, Cognition, Anthropic, xAI, NVIDIA, OpenAI. Mixed versions: Haiku, Grok and Nemotron v2.3; other lanes v2.2. Hard-gate outcomes (e.g. speech length or unsupported action claims) and transport/deadline failures are separate; latency percentiles summarize successful completions, not timeouts. Nemotron had four live responses, too few for useful quality or latency conclusions. The earlier Muse-only AAOS comparison was five prompts on one model, a different series.

## 8. Architecture

Q&A · 45 words · 20.8s estimated

The model composes an A2UI proposal from the component catalog. The runtime takes trusted vehicle state independently and decides what to admit. The native Android Automotive host renders the allowed result. Continuous Assurance checks models and policy separately. Native QNX was tested separately in QEMU.

**Cue (not spoken):** Point to the state path entering policy, not the model. Diagram adapted from the polished cut at 0:36.

## 9. Defect remediation

Q&A · 44 words · 20.3s estimated

The assurance suites uncovered the tag and malformed-child issues. A sealed challenge uncovered the raw NUL parser issue. Each competition fix was verified by an agent other than its author. The driving touch fix was on hardening only; the separate human-reported fix is excluded.

**Cue (not spoken):** Open an authorized PR only if asked. Do not mix branch evidence.

**Evidence / qualifiers (not spoken):** QNX #40 is the hardening fix counted in submission; QNX #37 in sessions.md is not the counted defect. Source: frozen METRICS.md and polished evidence manifest.

## 10. Autonomy boundaries

Q&A · 45 words · 20.8s estimated

Mike set the mission and constraints and retained direction and approvals. Dartbot delegated, and the Product Engineer coordinated engineering and verification. People also helped with setup. Zero manual steps refers only to execution of the reported assurance workflow. It does not mean no human involvement.

**Cue (not spoken):** Use when asked about humans in the loop. Keep the workflow denominator explicit.

**Evidence / qualifiers (not spoken):** Frozen submission separately records hands-on Outpost setup/restart and one externally authored guest-client commit.

## 11. Commercialization

Q&A · 44 words · 20.3s estimated

We’d propose a narrow parked pilot, agree thresholds up front, and compare task completion and integration effort against the existing experience. We’d also measure deadline performance and policy regressions. If the evidence supports it, the same safeguards could extend to more features and programs.

**Cue (not spoken):** Do not name an OEM or imply a signed commitment.

## 12. Safety limitations

Q&A · 42 words · 19.4s estimated

This is simulated and emulated evidence, not vehicle validation or certification. An OEM integration would need trustworthy vehicle signals, native testing on the target, and vehicle-specific distraction validation. The applicable cybersecurity, functional safety, and homologation processes would still have to be completed.

**Cue (not spoken):** Do not extrapolate a passing test corpus to safety guarantees.

## 13. Devin economics

Q&A · 45 words · 20.8s estimated

The observed output is a prototype and an assurance workflow with independent checks. We don’t have a publishable credit total or measured manual baseline here. For a fair comparison, count implementation, review, setup and retest hours against the same acceptance criteria and include tooling costs.

**Cue (not spoken):** If approved verified consumption becomes available, give the dated scope, not a budget or a dollar conversion. Do not present a speculative estimate as measured.

**Evidence / qualifiers (not spoken):** [VERIFY] Approved scoped Devin consumption from the account consumption page; the repo explicitly does not publish it. [VERIFY] Manual comparison inputs: same scope, staffing, quality bar and comparable human time logs. Estimate person-hours as the sum of task, review, setup and rerun hours, excluding parallel overlap only for calendar-time comparisons; no empirical inputs are supplied.
