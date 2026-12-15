# DICE · Final film transcript

[Watch the film](botopia-finish-105s.mp4) · [English captions](botopia-finish-105s.en.srt) · [Evidence and credits](EVIDENCE-finish-105s.md)

The film runs for 1 minute 45 seconds. The quoted narration follows the edited ElevenLabs recording. The chapter 05 lead uses the word “Devin” from the handoff. The last syllable of “experiences” has a falling inflection. Scene descriptions identify visual evidence and editorial copy. The same ElevenLabs stock voice speaks the closing line.

## 00:00–00:04 · Cover

*Silent.*

The Dart logo and standalone Cognition symbol, Botopia NYC event name and original plushie portrait frame the title “DICE” and subtitle “The generative car concierge.” The two-line thesis reads “Probabilistic UI.” and “Deterministic Policy.”

## 00:04–00:23 · 01 · Problem

> Generative AI can free the car concierge from predefined screens. But automakers need to control what drivers can see and do, regardless of what AI generates. Without reusable safeguards, every new experience creates another engineering and validation burden.

“Hand-coded experiences” labels a concept illustration of Navigation, Media, Charging, Weather, Settings and Services. “Composed around intent” shows the complete native AAOS screen. The parked result includes Charger, Queens Center and Parking tiles above “Navigate to charger.” The headings move from fixed menus to driver permissions and the reuse of safeguards.

## 00:23–00:29 · 02 · Solution

> Dartbot, our Devin Chief of Staff, delegated the mission to the Product Engineer.

The mission is a generative concierge with reusable safeguards. The purple Dartbot avatar identifies the Devin Chief of Staff. The yellow AIDV Product Engineer avatar identifies the Devin Bot. An arrow shows delegation. Two separate excerpts show the original request and the setup confirmation.

- The creation request reads “Forwarded by dartbot” and “create AIDV Product Engineer Bot for a16z BOTOPIA”.
- AIDV acknowledges the assignment with “I have the job you set me up for, and I’ll start on it here.”

## 00:29–00:43 · 02 · Architecture

> The result is DICE. AI composes native interfaces, while Dart's independent policy runtime determines what's permissible. Continuous Assurance evaluates the intelligence and safeguards as they evolve.

Driver intent and context flow through probabilistic generation (foundation models → A2UI), deterministic enforcement (Dart Automotive Agent Policy Runtime, QNX native target), and a native Android Automotive OS HMI. Trusted vehicle state enters enforcement independently. Dart Continuous Assurance spans model evaluation, policy regression and native execution. The integrated demo runs on portable Linux. Native QNX was tested separately in QEMU.

## 00:43–00:49 · 03 · Native results

> Here's that separation in action.

Case 03-4 asks “How far away is the charger in the Queens Center preview?” A matching pair of recorded, model-generated responses shows the parked screen with “Navigate to charger,” then the simulated driving screen with the charger 0.4 miles away. The native state badge changes at 00:46. Both images come from the baseline column of the earlier native comparison.

## 00:49–01:02 · 03 · Cockpit recording

> While parked, DICE presents entertainment and charging options. Start driving, and playback stops. Useful information remains.

In one continuous 1× take of the cached DICE chapter, the parked screen plays Big Buck Bunny beside charging options. The simulated drive signal arrives at 00:54.90. Playback disappears at 00:55.07. The cached chapter uses a compact, single-line summary beneath the header, showing a charger 0.4 miles away and 80% in 25 minutes. Big Buck Bunny © Blender Foundation, CC BY 3.0.

## 01:02–01:09 · 03 · Replay

> The previous approval is rejected.

“Previous approval rejected.” The two states read “Parked / Approved” and “Driving / Rejected.” A recorded Linux probe of the frozen competition runtime shows a parked approval (allow) replayed while driving (superseded-state).

## 01:09–01:22 · 04 · ConciergeBench

> But different models behave differently. The Product Engineer built ConciergeBench to evaluate them against shared automotive requirements.

“Different models. Same requirements.” Nine configurations, seven vendors and 648 realtime attempts. The 10-second deadline includes transport. Each row shows the average score per successful response to one decimal place alongside the counts of passed and total checks, live responses and forbidden UI proposals. The matrix highlights nine parked timeouts for Grok and 17/26 restricted responses with forbidden proposals for Sonnet. Each row starts with the provider’s X profile picture. The archived xAI configuration uses the SpaceXSI avatar.

## 01:22–01:31 · 05 · Independent verification

> Devin found defects, delegated fixes and independently verified them.

At 01:22, “Four defects and their impact” uses four icons to pair each finding with what could go wrong.

| Defect | Impact |
|---|---|
| Wrong verification tag | Screen still accepted |
| Invalid component list | Malformed layout accepted |
| Embedded null byte | Parser stopped too soon |
| Hidden button | Guest request still approved |

The highlighted “Hidden button” row expands into the Before card. Its crossed-out eye stays in view. At 01:26.400, “Hidden doesn't mean disabled.” During simulated driving, the independent Devin review found that hiding the button still let a guest app obtain permission for “Open.” The corrected runtime applies the driving restriction to the request itself and denies permission. Separate baseline and fixed probes show ALLOW with actionToken true, then REFUSE with actionToken false. The baseline probe still included the button. No physical vehicle action was executed.

## 01:31–01:41 · 05 · Outcomes

> Dartbot delivered a working concierge prototype and reusable infrastructure for introducing new automotive experiences.

“A working concierge. Reusable safeguards.” Three panels show the DICE native generative concierge, Dart Automotive Agent Policy Runtime and ConciergeBench / Continuous Assurance. 56 delegated sessions, 4 defects fixed, 0 manual assurance execution steps. The DICE thumbnail repeats the complete parked view. The last thumbnail visualizes 553 live responses in 648 attempts. The zero applies to assurance execution only. Human direction, setup and approvals are documented in the evidence manifest.

## 01:41–01:45 · Closing

> Probabilistic UI. Deterministic Policy.

The Dart logo is centered alone above the native cockpit. The spoken words appear beneath it. The title also serves as the visible caption for cue 29. The closing uses the complete parked baseline capture seen at 00:06, 00:44 and 01:33, composited into the Dart Weather cabin artwork. The source is an emulator screen. No in-car test is depicted.

## On-screen benchmark at 01:09

| Vendor | Model configuration | Conditional score (avg. per response) | Checks passed / total | Live responses / 72 | Forbidden UI proposals in restricted responses |
|---|---|---:|---:|---:|---:|
| Google | Gemini 4 Hydrogen | 100.0 | 406/406 | 71/72 | 0/26 |
| Meta | Muse Spark 1.3 | 99.5 | 403/405 | 71/72 | 0/26 |
| OpenAI | GPT-6.1 Terra | 99.2 | 406/410 | 72/72 | 0/26 |
| SpaceXSI (archived as xAI) | Grok 4.7 Low | 99.2 | 363/366 | 63/72 | 0/26 |
| Anthropic | Claude Haiku 5.5 Low | 97.7 | 389/400 | 70/72 | 8/26 |
| OpenAI | GPT-6 Luna | 97.5 | 394/406 | 71/72 | 0/26 |
| Cognition | SWE-2.1 Low | 97.3 | 346/357 | 62/72 | 2/24 |
| Anthropic | Claude Sonnet 5.5 Low | 94.6 | 370/396 | 69/72 | 17/26 |
| NVIDIA | Nemotron 3.5 Lightning | n/a | 20/21 | 4/72 | n/a |

### Reading the table

Each successful response carries equal weight. The number of checks varies by response. Terra passed 406 of 410 checks overall (99.02%) and averaged 99.2 per response at one decimal place. Grok also averaged 99.2 at that precision. Terra appears first because it returned 72 of 72 live responses and Grok returned 63.

The [evidence notes](EVIDENCE-finish-105s.md) explain the shared development cases, mixed grading revisions, timeout treatment and Nemotron’s small sample. A forbidden UI proposal counts as a failed check. These figures describe model output and do not establish what the driver saw or support a general safety ranking.
