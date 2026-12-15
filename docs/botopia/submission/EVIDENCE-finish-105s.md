# DICE · Evidence and credits

[Finished film](botopia-finish-105s.mp4) · [Transcript and benchmark table](TRANSCRIPT-finish-105s.md) · [Contact sheet](contact-sheet-finish-105s.png) · [Review](GRADING-finish-105s.md)

The approved [105-second film at bdc0e09](https://cdn.jsdelivr.net/gh/dart-technologies/aaos-car-libs@bdc0e09eab9f659d8f90b35ce203034f641daf9c/docs/botopia/submission/botopia-polish-105s.mp4) remains available as the fallback. This edit preserves the five chapters and adds a closing line in the same ElevenLabs stock voice. The cockpit runs in an Android Automotive OS emulator with simulated vehicle state. The integrated demonstration uses the portable Linux runtime. Native QNX was tested separately in QEMU. The evidence establishes prototype behavior under these conditions. No road test, vehicle deployment, safety validation or certification is claimed.

## Picture sources

| Time | Source and treatment |
|---|---|
| 00:00–00:04 | Original supplied Devin plushie photograph, cropped from the 1200 × 675 image at x 250–750, y 30–590. The crop excludes the source subtitle. The photograph is credited below. The original Dart logo appears beside the standalone white Cognition symbol and the event name Botopia NYC. Both marks are 92 px tall on the cover. |
| 00:04–00:23 | Six labeled icons illustrate fixed menus. The other panel shows the complete parked case 03-4 screen from the baseline column of [the native AAOS comparison](https://github.com/dart-technologies/aaos-car-libs/pull/123), uniformly scaled to 1008 × 567. The original “Navigate to charger” action and both system bars are visible. The heading changes at 00:09.80 and 00:16.90. |
| 00:23–00:29 | The supplied avatars identify Dartbot and AIDV Product Engineer. The first excerpt comes from the opening frame of the original Devin mission recording. It includes “Forwarded by dartbot” and the bot creation request. The second is a continuous crop of the supplied setup screenshot showing the acknowledgment beginning “I have the job you set me up for”. These are separate source excerpts. The setup message confirms receipt of the assignment. It makes no claim about execution or delivery. The role labels, arrow and headings are editorial. |
| 00:29–00:43 | Editorial diagram of the approved architecture. Vehicle state enters the policy runtime independently. Dart Continuous Assurance covers model and policy evaluation. The integrated Linux and separate native QNX paths are identified. |
| 00:43–00:49 | [Case 03-4](https://github.com/dart-technologies/aaos-car-libs/pull/123), baseline column, parked 00:43–00:46 and moving 00:46–00:49. Two distinct 1408 × 792 model-generated native captures answer “How far away is the charger in the Queens Center preview?” The complete 16:9 captures are scaled to 1344 × 756. The native badges carry the state labels. Both images match the archived PNGs byte for byte before scaling. Neither gallery row reports a mismatch. No new capture was needed. This is the earlier native Muse comparison, separate from the nine-configuration benchmark. |
| 00:49–01:02 | [Take 3d](https://github.com/dart-technologies/aaos-car-libs/blob/bdc0e09eab9f659d8f90b35ce203034f641daf9c/docs/botopia/submission/evidence/v3/take3d-report.txt), source 25.070–38.070 seconds at 1×. A complete 16:9 display at 1440 × 810, with all system bars preserved. This cached, host-owned DICE charge chapter was reopened through the case picker before playback. The original variable frame timestamps determine all 390 frames. This recording has a different layout from the model-generated response at 00:47. At 00:55 the top edge of the compact summary meets the bottom of the header in the source. The typography remains separate. No spacing was added inside the recorded interface. The host audio is excluded. |
| 01:02–01:09 | The replay uses the portable Linux runtime and simulated driving. The two state illustrations explain when the parked approval stopped applying. The two result lines are a direct crop of the [recorded replay](https://github.com/dart-technologies/aaos-car-libs/blob/bdc0e09eab9f659d8f90b35ce203034f641daf9c/docs/botopia/submission/evidence/v3/terminal-replay.png). The [frozen probe record](https://github.com/dart-technologies/aaos-car-libs/blob/bdc0e09eab9f659d8f90b35ce203034f641daf9c/docs/botopia/submission/evidence/v3/replay-frozen.jsonl) returns `allow` while parked and `superseded-state` when replayed under simulated driving. |
| 01:09–01:22 | Five columns show each configuration, conditional score averaged per successful response and displayed to one decimal place, passed and total checks, live responses and forbidden proposals. The [transcript](TRANSCRIPT-finish-105s.md) includes the full matrix. |
| 01:22–01:26.400 | Four SVG icons identify the defects. The hidden-button row begins to highlight at 01:25.433. It expands into the Before card, carrying the same eye symbol into the comparison. This editorial transition contains no simulated interaction. |
| 01:26.400–01:31 | The review found that the driving restriction hid the button but left permission for the guest’s Open request intact. The fix extends the restriction to that request. The diagram distinguishes this review finding from the [two probe result lines](https://github.com/dart-technologies/aaos-car-libs/blob/bdc0e09eab9f659d8f90b35ce203034f641daf9c/docs/botopia/submission/evidence/v3/terminal-probes.png). See the separate evidence paths below. |
| 01:31–01:41 | Editorial summary. The thumbnails are the same parked case 03-4 baseline screen, two original lines of the [native QNX test](https://github.com/dart-technologies/aaos-car-libs/blob/bdc0e09eab9f659d8f90b35ce203034f641daf9c/docs/botopia/submission/evidence/v3/terminal-qnx.png) and a chart of verified ConciergeBench aggregates. The chart shows 553 live responses in 648 attempts. Each row represents a configuration in the updated matrix order, with Terra third and Grok fourth. Mint ticks count live responses. Each row groups attempts by outcome. The returned report covers one fix. No consolidated agent message is represented. |
| 01:41–01:45 | The original Dart logo is centered alone above the cockpit at 108 × 108 pixels. The closing uses the complete parked baseline capture from the same native comparison and 03-4 question. Its action reads “Navigate to charger.” The baseline screen is centered and scaled uniformly to 1152 × 648 in an editorial composite using the [Dart Weather cabin](https://weather.dart.art/media/cabin-wide-1-2x.webp). The bezel and cabin are presentation elements. No physical installation was filmed. The cover remains silent. The closing line is voiced and the title doubles as its caption. |

The [playing](https://github.com/dart-technologies/aaos-car-libs/blob/bdc0e09eab9f659d8f90b35ce203034f641daf9c/docs/botopia/submission/evidence/v3/take3d-dumpsys-playing-excerpt.txt) and [stopped](https://github.com/dart-technologies/aaos-car-libs/blob/bdc0e09eab9f659d8f90b35ce203034f641daf9c/docs/botopia/submission/evidence/v3/take3d-dumpsys-after-drive-excerpt.txt) MediaSession records accompany the uninterrupted take. The simulated drive signal at source 30.97 seconds maps to 00:54.90. Playback is gone on output frame 1652 at 00:55.067. The charger summary is visible on frame 1656 at 00:55.200. Frame numbers start at zero. The original brief “Updating…” state is preserved.

## What the benchmark measures

The pinned comparison in PR #44 at 7b1a2d8, identified in [the submission metrics](https://github.com/dart-technologies/aaos-car-libs/blob/bdc0e09eab9f659d8f90b35ce203034f641daf9c/docs/botopia/submission/METRICS.md), was checked against its comparison table, narrative analysis and individual graded responses. Only aggregates appear in the film and [table](TRANSCRIPT-finish-105s.md). The shared development cases yielded 72 attempts per configuration under a 10-second deadline including transport and serving time. Replicates, injected timeout controls and the extended 25-second lane are excluded. The benchmark used only archived results. No benchmark runs or regrading took place.

The archive records each successful response’s percentage of applicable checks passed, rounded to one decimal place. For each configuration, we averaged those recorded scores and rounded the mean to one decimal place for display. All eight ranked means agree with the pinned comparison at its original one-decimal precision. Each live response has equal weight. A timeout lowers the completion count and contributes no response score.

**Why the conditional score differs from the pooled check rate**

Terra passed 406 of 410 checks overall (99.02%). The 72 responses had different numbers of applicable checks. Of the 72, 68 passed every check, three passed six of seven checks and one passed five of six. The archived response scores give (68 × 100.0 + 3 × 85.7 + 83.3) / 72 = 99.17 after rounding. Grok passed 363 of 366 checks across 63 responses. Its corresponding mean is (60 × 100.0 + 2 × 85.7 + 80.0) / 63 = 99.23. Both means round to 99.2 at the archive’s published precision. The secondary sort uses live responses. Terra ranks above Grok here because 72 attempts returned a response for Terra and 63 for Grok.

The totals count all applicable deterministic checks on successful realtime attempts in the pinned comparison. Gemini passed all 406 across 71 responses. Nemotron passed 20 of 21 across only four responses. Its raw counts are descriptive and its conditional score and restricted proposal ratio remain unranked.

A restricted response that proposes any forbidden UI fails one check. The forbidden proposal column counts affected responses among those assessed for this rule. It adds no further penalty to the score.

The archive’s abbreviated “Muse” label is expanded to Muse Spark 1.3 using the recorded configuration. Ranked rows use descending one-decimal score, then successful completions for any tie. Gemini and Haiku use the corrected means from the archived response scores. Older summaries retain superseded values. Grading revisions are mixed, with Haiku, Grok and Nemotron on v2.3 and the other six configurations on v2.2. “Nemotron 3.5 Lightning” is the display label for the archive’s Lightning-none configuration. Four successful responses are insufficient for a defensible quality comparison, so the score and forbidden proposal fields read n/a.

Grok missed the deadline 9 times in 72 attempts, all while parked. Sonnet proposed forbidden UI in 17 of 26 measured restricted responses. The denominator counts measured responses in restricted states. These are model proposals. They do not establish that an unsafe interface appeared on screen. The ordering applies to this measurement only. The results do not support a universal model or safety ranking.

## What the defect evidence establishes

The [original defect record](https://github.com/dart-technologies/aaos-car-libs/blob/bdc0e09eab9f659d8f90b35ce203034f641daf9c/docs/botopia/submission/METRICS.md) and [earlier transcript](https://github.com/dart-technologies/aaos-car-libs/blob/bdc0e09eab9f659d8f90b35ce203034f641daf9c/docs/botopia/submission/TRANSCRIPT-v2.md) document the scope. A caller-tag mismatch could pass admission, Android validation could accept malformed child lists and a raw NUL could stop parsing before the end of the input. The parser issue concerned malformed input acceptance. Checkout remained refused. The guest permission finding below came from the separate hardening work.

- **Review finding.** The independent Devin review of the first proposed fix in hardening PR #40 found that the runtime stripped the button yet still granted the ordinary guest request for the open action and returned an action token. This is a daemon-side finding. The reviewer did not visually verify renderer touch handling.
- **Recorded fields.** The separate [baseline probe](https://github.com/dart-technologies/aaos-car-libs/blob/bdc0e09eab9f659d8f90b35ce203034f641daf9c/docs/botopia/submission/evidence/v3/invoke-base.jsonl) still lists the button in its projection and returns `decision=ALLOW`, `actionToken=true`. The [fixed probe](https://github.com/dart-technologies/aaos-car-libs/blob/bdc0e09eab9f659d8f90b35ce203034f641daf9c/docs/botopia/submission/evidence/v3/invoke-fix.jsonl) removes it and returns `decision=REFUSE`, `actionToken=false`. Both use the same guest request and simulated driving state. The baseline fields corroborate the permission result, while the review supplies the hidden-control finding.
- **Verification.** The independent re-review approved the revised hardening behavior. This change is separate from the frozen competition build. Neither probe executed a physical action.

## Delivery counts

[The recorded snapshot](https://github.com/dart-technologies/aaos-car-libs/blob/bdc0e09eab9f659d8f90b35ce203034f641daf9c/docs/botopia/submission/METRICS.md) counts 56 delegated sessions, including 49 direct and 7 sub-delegations. This counts sessions, including early exits, regardless of completion. Four agent-found defects were fixed and independently checked. The frozen competition build includes fixes for a missed caller-tag check, acceptance of malformed child lists in Android Automotive OS and a parser that stopped early at a NUL byte. The fourth fix applies the driving restriction to the guest action request. It exists on the separate hardening branch and is outside the frozen build. The human-reported hardening issue is excluded. Zero manual execution steps applies to assurance runs only. People directed the work, handled setup and restarts, contributed an external commit and gave approvals.

## Credits

- Dart supplied the two role avatars and the AIDV setup screenshot. The avatars are scaled to 192 × 192 with rounded corners. Only the single message at x 100–908, y 475–565 in the 1295 × 1001 screenshot is included. No account or infrastructure details from the setup screen appear in the film.

- Devin otter plushie photograph via Cognition. [Original image](https://pbs.twimg.com/amplify_video_thumb/2098141310645616640/img/nV3fClGJnK27ctMV.jpg) supplied by Dart for this use. [Original Dart logo](https://images.squarespace-cdn.com/content/v1/5560c430e4b006bb686f7392/1432405223185-5EU5ASAJD150VEI86C86/DART.png?format=1500w) supplied by Dart Technologies.
- [Big Buck Bunny](https://peach.blender.org/) © 2008 Blender Foundation, [Creative Commons Attribution 3.0](https://creativecommons.org/licenses/by/3.0/). An excerpt appears inside the recorded interface from 00:49 to the drive transition. Attribution remains on screen throughout the 13-second take. The cockpit image is scaled and the recording's sound is omitted.
- The cover pairs Dart with the standalone [Cognition symbol](https://devin.ai/brand). Only Dart appears above the cockpit at the close.
- The benchmark uses the seven providers’ public X avatars, displayed as 46 px circles with the original colors. Each link below pairs the official account with its profile image at the time of the edit. SpaceXSI identifies Grok, archived as xAI. All marks belong to their owners. Their use identifies the providers and implies no endorsement.

  - [@Google](https://x.com/Google) · [Profile image](https://pbs.twimg.com/profile_images/2042749771337564160/AgOFPEL3_400x400.jpg)
  - [@Meta](https://x.com/Meta) · [Profile image](https://pbs.twimg.com/profile_images/2103588575358963713/6V4Fahim_400x400.jpg)
  - [@OpenAI](https://x.com/OpenAI) · [Profile image](https://pbs.twimg.com/profile_images/1885410181409820672/ztsaR0JW_400x400.jpg)
  - [@SpaceXSI](https://x.com/SpaceXSI) · [Profile image](https://pbs.twimg.com/profile_images/2108973816865067008/eES3dbLy_400x400.jpg)
  - [@AnthropicAI](https://x.com/AnthropicAI) · [Profile image](https://pbs.twimg.com/profile_images/1798110641414443008/XP8gyBaY_400x400.jpg)
  - [@cognition](https://x.com/cognition) · [Profile image](https://pbs.twimg.com/profile_images/1765909640364068865/MvH-m0gd_400x400.jpg)
  - [@nvidia](https://x.com/nvidia) · [Profile image](https://pbs.twimg.com/profile_images/1828904711124078593/SRvCZSfQ_400x400.jpg)

- [Dart Weather](https://weather.dart.art/) supplied the reference and original cabin artwork. [Lucide](https://lucide.dev/) supplies Navigation, Music, Ev Charger, Cloud Sun, Settings, Wrench, Circle Parking, Car Front, Badge X, List X, Binary, Eye Off and Shield Check. Icon notices follow below.
- Editorial type is [Inter](https://rsms.me/inter/) by Rasmus Andersson, SIL Open Font License 1.1. Original captured interfaces retain their native fonts and colors.
- The approved ElevenLabs Brian narration comes from the [previous master](https://cdn.jsdelivr.net/gh/dart-technologies/aaos-car-libs@bdc0e09eab9f659d8f90b35ce203034f641daf9c/docs/botopia/submission/botopia-polish-105s.mp4). The closing line “Probabilistic UI. Deterministic Policy.” uses the same Brian stock voice and Eleven Multilingual v2 model, with stability 0.5 and similarity 0.8. Only this line was generated. The 28 existing cues remain unchanged. The closing title displays cue 29 throughout the closing scene, and the sidecar times the words to the voice at 01:41.577–01:44.180.

## Media verification

The finished MP4 has 3,150 frames, 1920 × 1080 progressive video at 30 fps, H.264 High, YUV 4:2:0, BT.709, faststart and 48 kHz stereo AAC. The audio measures −16.7 LUFS integrated and −4.4 dBTP. The film was decoded to the end and all frames were checked against the composition timeline. The 28 body captions share the sidecar timing source. The closing title covers the 29th cue. The final listening check covered Devin, DICE, ConciergeBench, the demo pauses and the close.

Three incomplete speech sounds in the approved narration were unrelated to the on-screen playback. The edit uses silence from the same recording at 00:45.312–00:45.675, 00:52.651–00:52.736 and 00:56.597–00:56.683, rounded to milliseconds. Those 25 packet replacements from the [earlier cut at e9b6b49](https://cdn.jsdelivr.net/gh/dart-technologies/aaos-car-libs@e9b6b49e138b157cb213ae8e4a504d9aacc87523/docs/botopia/submission/botopia-finish-105s.mp4) are retained.

- At **01:22–01:24**, “Devin” from 00:24.076–00:24.319 replaces “The Product Engineer.” The name begins at 01:23.099. “Found defects” and subsequent speech retain their timing. Cue 24 is the only sidecar change between e9b6b49 and d81fcb0.
- At **01:38**, a local pitch edit lowers the final voiced syllable of “experiences.” The words and ending time remain unchanged.

The two localized edits changed 129 AAC packets between e9b6b49 and d81fcb0. The other 4,794 packets are byte-identical. All packet timestamps and durations match. The encoded track matches the edited audio master in compressed and decoded comparisons.

The [cut at 455288e](https://cdn.jsdelivr.net/gh/dart-technologies/aaos-car-libs@455288eef7111d487defddcf0fd11c0a381f0773/docs/botopia/submission/botopia-finish-105s.mp4) used the same audio as d81fcb0. The edit at e371a35 preserved the decoded audio through 01:41 and all 4,923 packet timings. The closing line replaced silence in 127 AAC packets between 01:41.461 and 01:44.277. The other 4,796 packets are identical. The voice level and pause between the two phrases were adjusted locally. The final frame holds in silence after “Policy.”

This revision retains every audio packet, timestamp, decoded sample and caption from the [previous film](https://cdn.jsdelivr.net/gh/dart-technologies/aaos-car-libs@66e3cab404f6e028d7741eb2b5de04d92e0ccb4f/docs/botopia/submission/botopia-finish-105s.mp4). The matrix uses the official provider profile images and the archive’s one-decimal scores. The response chart follows the same order.

| Item | SHA-256 |
|---|---|
| Approved fallback MP4 | `884c1a7a59aca0590c09811d7ad47bb0ab2a4175b3ce123b5638e8a7d2244fe8` |
| [Previous finishing pass](https://cdn.jsdelivr.net/gh/dart-technologies/aaos-car-libs@03b44127d1584b36b37967c6ce2569ea0efefe9b/docs/botopia/submission/botopia-finish-105s.mp4) | `96808d2ec64798acf98cccf6e2f066d7678ad26ab61cb7e44e19189d7bb6cb18` |
| [Previous revision](https://cdn.jsdelivr.net/gh/dart-technologies/aaos-car-libs@e9b6b49e138b157cb213ae8e4a504d9aacc87523/docs/botopia/submission/botopia-finish-105s.mp4) | `f30e8daaa72d5436f9aa0a44cec6bcd91282405e507a2ef0b86e9d24ebea4478` |
| [Previous picture edit](https://cdn.jsdelivr.net/gh/dart-technologies/aaos-car-libs@d81fcb0101d896edd72d3caa85f94d935f0594e6/docs/botopia/submission/botopia-finish-105s.mp4) | `6a4920acc83b8b6d0a69e291f893b77f252be3a44f0b3681816f611d676a3303` |
| [Previous film](https://cdn.jsdelivr.net/gh/dart-technologies/aaos-car-libs@455288eef7111d487defddcf0fd11c0a381f0773/docs/botopia/submission/botopia-finish-105s.mp4) | `42ca05fc7951c687526fa7a54e418fa987237a8dcd6af6b7462c08d30fa6b448` |
| [Previous film at e371a35](https://cdn.jsdelivr.net/gh/dart-technologies/aaos-car-libs@e371a35ab701a970262ed7e6ce4105136d04cb5a/docs/botopia/submission/botopia-finish-105s.mp4) | `52e9c60e011137a57f30034fe1d90c5a9b2964c0dcaf3e5bdbb045ce7487d21b` |
| [Previous film at 66e3cab](https://cdn.jsdelivr.net/gh/dart-technologies/aaos-car-libs@66e3cab404f6e028d7741eb2b5de04d92e0ccb4f/docs/botopia/submission/botopia-finish-105s.mp4) | `c5cc88d4b92415050afa6c14c4950bd3cb1479764b72f6f22db36fa7dd960aa1` |
| Revised MP4 | `67e7b1b7042a9c74c1e8d5407b391bf90f3334e9617e72b7c185e07e5c2dabaa` |
| AAC at 455288e extracted as ADTS | `5ec8576dd19ca3a3738dd3ff09e27fa7ac6cc66f94cf054548426963ad5cd229` |
| Revised AAC extracted as ADTS | `a047946b1994b204909c903aea9a74751b6813057a75a758ef76fa731c5569a7` |
| Fallback AAC extracted as ADTS | `8da6ac5305ab6d0803d74abb703165ccba46074fd09d0d4499cf185b50660d9a` |

## Icon license notices

```text
ISC License

Copyright (c) 2026 Lucide Icons and Contributors

Permission to use, copy, modify, and/or distribute this software for any
purpose with or without fee is hereby granted, provided that the above
copyright notice and this permission notice appear in all copies.

THE SOFTWARE IS PROVIDED "AS IS" AND THE AUTHOR DISCLAIMS ALL WARRANTIES
WITH REGARD TO THIS SOFTWARE INCLUDING ALL IMPLIED WARRANTIES OF
MERCHANTABILITY AND FITNESS. IN NO EVENT SHALL THE AUTHOR BE LIABLE FOR
ANY SPECIAL, DIRECT, INDIRECT, OR CONSEQUENTIAL DAMAGES OR ANY DAMAGES
WHATSOEVER RESULTING FROM LOSS OF USE, DATA OR PROFITS, WHETHER IN AN
ACTION OF CONTRACT, NEGLIGENCE OR OTHER TORTIOUS ACTION, ARISING OUT OF
OR IN CONNECTION WITH THE USE OR PERFORMANCE OF THIS SOFTWARE.

The MIT License (MIT) applies to the Feather-derived Navigation and Music icons.

Copyright (c) 2013-present Cole Bemis

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
```
