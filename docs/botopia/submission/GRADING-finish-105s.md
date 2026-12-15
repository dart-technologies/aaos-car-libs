# DICE · Paired blind design review

**One fresh reviewer preferred the approved fallback, 89 to 82.** The reviewed finishing render was revised after scoring. The published film has passed the production checks below, but has no new independent score. No A+ rating is claimed.

## Method and scores

One independent AI review agent with no project conversation received two local MP4 copies labeled A and B. The assignment and viewing order were randomized separately. The reviewer saw B first and A second, sampled frames at 1080p and 50%, stepped through the driving transition, decoded both films, computed both hashes and listened to the narration by ear. The same five questions, point weights and evidence gates from the approved review brief applied to both files. The identities below were resolved after the review.

| Criterion | Maximum | A · approved fallback | B · finishing render | B minus A |
|---|---:|---:|---:|---:|
| Narrative cohesion and commercial problem | 25 | 21 | 20 | −1 |
| Architecture and benchmark accuracy | 20 | 19 | 17 | −2 |
| Actual software proof | 25 | 23 | 22 | −1 |
| Devin autonomy and delivered outcomes | 20 | 19 | 16 | −3 |
| Craft, legibility and sound | 10 | 7 | 7 | 0 |
| **Total** | **100** | **89** | **82** | **−7** |

A is the [approved bdc0e09 cut](https://cdn.jsdelivr.net/gh/dart-technologies/aaos-car-libs@bdc0e09eab9f659d8f90b35ce203034f641daf9c/docs/botopia/submission/botopia-polish-105s.mp4), SHA-256 `884c1a7a59aca0590c09811d7ad47bb0ab2a4175b3ce123b5638e8a7d2244fe8`. B was the pre-correction render, SHA-256 `0725acaf0b40e569ca60cb9e95bfe263ef3a6b9d9a081d0d5c16d743f36707ea`. The [evidence manifest](EVIDENCE-finish-105s.md) gives the delivered hash.

The reviewer preferred B’s opening, changing commercial headings, larger sequential native results and alignment of the external driving label with the actual app. A made the handoff, independent review and specific returned engineering report easier to check. Its side-by-side comparison and benchmark context also helped. The reviewer considered B’s sorted matrix vulnerable to a leaderboard interpretation despite its qualification.

The earlier 82.5 average for the fallback came from a different panel and comparison. It was not used to score this pair. A single review cannot measure disagreement between viewers, and neither file’s order was counterbalanced across a panel.

## Cold comprehension

| Question | Reviewer’s understanding of both cuts |
|---|---|
| Why is generative HMI commercially valuable, and why is adding it directly insufficient? | Composing around intent reduces the need to hand-build each combination. Automakers still need independent control of what is visible and permitted. Neither cut quantifies savings. |
| What does AI propose, what does Dart determine, and where is the vehicle state sourced? | The model proposes native UI through A2UI. The runtime decides what is permitted using a separate, trusted state input. The signals are simulated. The films distinguish integrated portable Linux from separate native QNX testing. |
| What real changes did you observe on the cockpit, and what did the refusal prove? | The generation case keeps the 0.4-mile answer. In the cached take, playback, nearby chargers and the slider disappear. The charge summary remains. A separate Linux test rejects an old parked approval as superseded. |
| What is ConciergeBench measuring, and why are different models not interchangeable? | Proposal compliance and timely completion differ. Sonnet proposed forbidden UI in 17/26 restricted responses. Grok missed nine deadlines in 72 attempts. |
| What was assigned to Dartbot, what did the Product Engineer do, and what was returned? | Dartbot delegated a generative concierge with independent policy. The Product Engineer built the benchmark, found defects, delegated fixes and verified them. DICE, the runtime and assurance tools were delivered. The reviewer understood the defect split and human role. |

## Gates, disagreements and corrections

| Gate | Finding and action |
|---|---|
| Playback and primary evidence | Both local films decoded in full. The reviewer counted 19 of 26 demo seconds as native emulator imagery, including 13 seconds of continuous capture. Both separated generated screens, cached recording and frozen replay. A’s exterior driving label appeared two frames early. B’s followed the visible state. |
| Handoff and verification | The reviewer wanted more direct provenance. The delivery restores the original forwarded creation request, names the three assurance activities and makes safeguard reuse explicit in the problem chapter. The delivery summary stays editorial because the available return covers a single fix. |
| Defect | B’s hidden-control statement seemed to conflict with its baseline footnote. The revised film attributes the hidden-button finding to the Devin review, explains the change to guest permissions, and separately labels the baseline and fixed probes with their actual button state. The manifest documents the hardening scope. The film identifies simulated driving. The manifest records that neither probe executed a vehicle action. |
| Benchmark | The reviewer correctly recalled nine configurations, 648 attempts and both highlighted failure modes. B omitted parked-only timeout context and transport. Both were restored. The matrix retains the requested ordering. The evidence notes and transcript document its limits. |
| Credits and claims | Both credit Big Buck Bunny and disclose simulation and certification limits. Only A credits the plushie on screen. The finishing brief puts its credit in the manifest. The reviewer identified no production, physical-actuation or zero-human claim. |
| Readability and sound | Captions matched the speech. No clipping was observed. Some native detail and footnotes were small at half scale. The reviewer heard clear names, including Devin and ConciergeBench, and brief stray speech onsets around 00:45.54, 00:52.69 and 00:56.63 in both files. The long silent bookends slowed the pacing for this viewer. The [first published finish](https://cdn.jsdelivr.net/gh/dart-technologies/aaos-car-libs@03b44127d1584b36b37967c6ce2569ea0efefe9b/docs/botopia/submission/botopia-finish-105s.mp4) kept the entire audio track. The following revision removed those fragments. The latest audio changes are described below. |
| Independent limits | The reviewer could not authenticate the internal source records, rights, review independence or public playback from the two local files. Those checks are distinct from the blind scores. |

## Production checks after review

The [contact sheet](contact-sheet-finish-105s.png) covers 21 frames, including both native responses, playback, the driving transition, the hidden-button expansion and the closing line. The revised compositions were inspected at full and half size before encoding. The finished file decoded through all 3,150 frames. The 390 frames of continuous recording use the original timestamps. All body captions and the new closing cue were checked against the final timeline. The encoded and decoded audio match the edited master. The [evidence manifest](EVIDENCE-finish-105s.md) records the changes and hashes.

## Subsequent finishing changes

After the paired review, the film received the Dart × Cognition lockup, Botopia NYC name, menu icons, simpler native-state labeling, a parked-to-driving replay diagram, seven official provider marks and an explanation of why the guest request changed from ALLOW to REFUSE. The delivered outcomes now use a chart of actual benchmark counts in place of duplicate cockpit imagery. Human direction and the scope of the summary remain in the manifest. The closing composition places the authentic interface in Dart Weather’s cabin artwork. Three stray speech fragments were removed from the original track.

The previous cut at d81fcb0 introduced a standalone Cognition symbol and a labeled crop in the problem chapter. A note above the matrix explains that only successful responses receive scores. The table expands the Muse name, keeps the source order and aligns the provider marks. Chapter 05 opens with “Devin found defects” using existing speech and originally distinguished the three fixes in the competition build from the separate driving fix. The revised takeaway reads “A working concierge. Reusable safeguards.” The last word has a falling cadence. The cockpit is centered above the thesis and uses the same request’s native baseline capture, with a distinct navigation action.

The cut at 455288e matches both logo heights, removes the divider and uses the full baseline “Navigate to charger” screen wherever the parked 03-4 image appears. Its paired driving capture precedes the uncut cached demonstration. The matrix explains Gemini’s 406 successful checks. The four findings and their impact appear before the guest permission example. The manifest retains the branch distinction. The narration and caption timing carry over unchanged.

The cut at e371a35 removes two probe footers and moves the detailed benchmark qualifications to the supporting documents. Each configuration shows passed and total checks. A single sentence explains the equal rounded scores. Four icons identify the findings, and the hidden-button row expands into the permission comparison. The closing title is now voiced in the same stock voice. The first 101 seconds of audio remain unchanged. These later changes were outside the blind review.

The cut at 66e3cab adds the supplied avatars and a separate assignment acknowledgment, shows two-decimal means of archived response scores and removes the benchmark footer. In that cut Grok precedes Terra in the matrix and delivery chart. Only the Dart mark appears above the closing cockpit. The audio and English captions match e371a35 exactly. The setup excerpt confirms receipt of the assignment and does not change the evidence for the outcomes.

The current edit uses the companies’ circular X avatars in the benchmark. Conditional scores return to one decimal place. Terra and Grok each display 99.2, so live responses put Terra first in the matrix and the outcome chart. The audio and captions match 66e3cab.

These changes were checked in production. The single blind comparison above was not repeated, so the scores apply only to the two identified files.
