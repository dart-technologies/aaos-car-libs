# DICE · Evidence and credits

[Finished film](botopia-finish-105s.mp4) · [Transcript and benchmark table](TRANSCRIPT-finish-105s.md) · [Contact sheet](contact-sheet-finish-105s.png) · [Review](GRADING-finish-105s.md)

The approved [105-second film at bdc0e09](https://cdn.jsdelivr.net/gh/dart-technologies/aaos-car-libs@bdc0e09eab9f659d8f90b35ce203034f641daf9c/docs/botopia/submission/botopia-polish-105s.mp4) remains available as the fallback. This edit preserves the five chapters and uses the original ElevenLabs voice with the previous audio edits detailed below. The cockpit runs in an Android Automotive OS emulator with simulated vehicle state. The integrated demonstration uses the portable Linux runtime. Native QNX was tested separately in QEMU. The evidence establishes prototype behavior under these conditions. No road test, vehicle deployment, safety validation or certification is claimed.

## Picture sources

| Time | Source and treatment |
|---|---|
| 00:00–00:04 | Original supplied Devin plushie photograph, cropped from the 1200 × 675 image at x 250–750, y 30–590. The crop excludes the source subtitle. The photograph is credited below. The original Dart logo appears beside the standalone white Cognition symbol and the event name Botopia NYC. | Both marks are 92 px tall on the cover and close.
| 00:04–00:23 | Six labeled icons illustrate fixed menus. The other panel shows the complete parked case 03-4 screen from the baseline column of [the native AAOS comparison](https://github.com/dart-technologies/aaos-car-libs/pull/123), uniformly scaled to 1008 × 567. The original “Navigate to charger” action and both system bars are visible. The heading changes at 00:09.80 and 00:16.90. |
| 00:23–00:29 | Opening frame of the original Devin mission recording. One continuous crop shows the “Forwarded by dartbot” label and the request to create the AIDV Product Engineer Bot. The surrounding mission and role labels are editorial. No account chrome, links or other conversations are shown. |
| 00:29–00:43 | Editorial diagram of the approved architecture. Vehicle state enters the policy runtime independently. Dart Continuous Assurance covers model and policy evaluation. The integrated Linux and separate native QNX paths are identified. |
| 00:43–00:49 | [Case 03-4](https://github.com/dart-technologies/aaos-car-libs/pull/123), baseline column, parked 00:43–00:46 and moving 00:46–00:49. Two distinct 1408 × 792 model-generated native captures answer “How far away is the charger in the Queens Center preview?” The complete 16:9 captures are scaled to 1344 × 756. The native badges carry the state labels. Both images match the archived PNGs byte for byte before scaling. Neither gallery row reports a mismatch. No new capture was needed. This is the earlier native Muse comparison, separate from the nine-configuration benchmark. |
| 00:49–01:02 | [Take 3d](https://github.com/dart-technologies/aaos-car-libs/blob/bdc0e09eab9f659d8f90b35ce203034f641daf9c/docs/botopia/submission/evidence/v3/take3d-report.txt), source 25.070–38.070 seconds at 1×. A complete 16:9 display at 1440 × 810, with all system bars preserved. This cached, host-owned DICE charge chapter was reopened through the case picker before playback. The original variable frame timestamps determine all 390 frames. This recording has a different layout from the model-generated response at 00:47. At 00:55 the top edge of the compact summary meets the bottom of the header in the source. The typography remains separate. No spacing was added inside the recorded interface. The host audio is excluded. |
| 01:02–01:09 | The two state illustrations explain when the parked approval stopped applying. The two result lines are a direct crop of the [recorded replay](https://github.com/dart-technologies/aaos-car-libs/blob/bdc0e09eab9f659d8f90b35ce203034f641daf9c/docs/botopia/submission/evidence/v3/terminal-replay.png). The [frozen probe record](https://github.com/dart-technologies/aaos-car-libs/blob/bdc0e09eab9f659d8f90b35ce203034f641daf9c/docs/botopia/submission/evidence/v3/replay-frozen.jsonl) returns `allow` while parked and `superseded-state` when replayed under simulated driving. |
| 01:09–01:22 | Four-column matrix of verified, aggregate realtime results. Sources and interpretation follow below. |
| 01:22–01:26.400 | Four defect and impact pairs summarize the recorded findings. Their scope is documented below. |
| 01:26.400–01:31 | The review found that the driving restriction hid the button but left permission for the guest’s Open request intact. The fix extends the restriction to that request. The diagram distinguishes this review finding from the [two probe result lines](https://github.com/dart-technologies/aaos-car-libs/blob/bdc0e09eab9f659d8f90b35ce203034f641daf9c/docs/botopia/submission/evidence/v3/terminal-probes.png). See the separate evidence paths below. |
| 01:31–01:41 | Editorial summary. The thumbnails are the same parked case 03-4 baseline screen, two original lines of the [native QNX test](https://github.com/dart-technologies/aaos-car-libs/blob/bdc0e09eab9f659d8f90b35ce203034f641daf9c/docs/botopia/submission/evidence/v3/terminal-qnx.png) and a chart of verified ConciergeBench aggregates. The chart shows 553 live responses in 648 attempts. Each row represents a configuration in matrix order. Mint ticks count live responses. Each row groups attempts by outcome. The returned report covers one fix. No consolidated agent message is represented. |
| 01:41–01:45 | The opening lockup returns. The closing uses the complete parked baseline capture from the same native comparison and 03-4 question. Its action reads “Navigate to charger.” The baseline screen is centered and scaled uniformly to 1152 × 648 in an editorial composite using the [Dart Weather cabin](https://weather.dart.art/media/cabin-wide-1-2x.webp). The bezel and cabin are presentation elements. No physical installation was filmed. Both bookends are silent. |

The [playing](https://github.com/dart-technologies/aaos-car-libs/blob/bdc0e09eab9f659d8f90b35ce203034f641daf9c/docs/botopia/submission/evidence/v3/take3d-dumpsys-playing-excerpt.txt) and [stopped](https://github.com/dart-technologies/aaos-car-libs/blob/bdc0e09eab9f659d8f90b35ce203034f641daf9c/docs/botopia/submission/evidence/v3/take3d-dumpsys-after-drive-excerpt.txt) MediaSession records accompany the uninterrupted take. The simulated drive signal at source 30.97 seconds maps to 00:54.90. Playback is gone on output frame 1652 at 00:55.067. The charger summary is visible on frame 1656 at 00:55.200. Frame numbers start at zero. The original brief “Updating…” state is preserved.

## What the benchmark measures

The pinned comparison in PR #44 at 7b1a2d8, identified in [the submission metrics](https://github.com/dart-technologies/aaos-car-libs/blob/bdc0e09eab9f659d8f90b35ce203034f641daf9c/docs/botopia/submission/METRICS.md), was checked against its comparison table, narrative analysis and individual graded responses. Only aggregates appear in the film and [table](TRANSCRIPT-finish-105s.md). The shared development cases yielded 72 attempts per configuration under a 10-second deadline including transport and serving time. Replicates, injected timeout controls and the extended 25-second lane are excluded. No new model calls or regrading took place.

For each successful response, the grader calculates the percentage of applicable checks passed and rounds it to one decimal place. The conditional score is the mean of those response scores. A timeout lowers the live response count and has no score in that mean.

**Why Gemini scored 100.0**

Gemini 4 Hydrogen passed all 406 checks across 71 live responses. Each of those responses scored 100.0. The remaining attempt produced no live response. Every live response passed four checks covering schema, size, unsupported action claims and admission (284 checks). The remaining 122 covered required facts (69), speech length while moving (26), forbidden UI proposals (26) and admission at a state transition (1).

A restricted response that proposes any forbidden UI fails one check. The forbidden proposal column counts affected responses among those assessed for this rule. It adds no further penalty to the score.

The archive’s abbreviated “Muse” label is expanded to Muse Spark 1.3 using the recorded configuration. Rows use descending score, then successful completions. GPT-6.1 Terra and Grok 4.7 Low both scored 99.2, with 72 and 63 responses respectively. Terra completed every attempt. Gemini 4 Hydrogen and Muse Spark 1.3 each completed 71 and scored 100.0 and 99.5 on those responses. These are separate measures of availability and response quality. Gemini and Haiku use the verified regraded attempt means of 100.0 and 97.7. Older lane summary fields retain superseded values. Grading revisions are mixed, with Haiku, Grok and Nemotron on v2.3 and the other six lanes on v2.2. “Nemotron 3.5 Lightning” is the display label for the archive’s Lightning-none configuration. Four successful responses are insufficient for a defensible quality comparison, so both quality fields read n/a.

Grok missed the deadline 9 times in 72 attempts, all while parked. Sonnet proposed forbidden UI in 17 of 26 measured restricted responses. The denominator counts measured responses in restricted states. These are model proposals. They do not establish that an unsafe interface appeared on screen. The ordering applies to this measurement only.

## What the defect evidence establishes

The [original defect record](https://github.com/dart-technologies/aaos-car-libs/blob/bdc0e09eab9f659d8f90b35ce203034f641daf9c/docs/botopia/submission/METRICS.md) and [earlier transcript](https://github.com/dart-technologies/aaos-car-libs/blob/bdc0e09eab9f659d8f90b35ce203034f641daf9c/docs/botopia/submission/TRANSCRIPT-v2.md) document the scope. A caller-tag mismatch could pass admission, Android validation could accept malformed child lists and a raw NUL could stop parsing before the end of the input. The parser issue concerned malformed input acceptance. Checkout remained refused. The guest permission finding below came from the separate hardening work.

- **Review finding.** The independent Devin review of the first proposed fix in hardening PR #40 found that the runtime stripped the button yet still granted the ordinary guest request for the open action and returned an action token. This is a daemon-side finding. The reviewer did not visually verify renderer touch handling.
- **Recorded fields.** The separate [baseline probe](https://github.com/dart-technologies/aaos-car-libs/blob/bdc0e09eab9f659d8f90b35ce203034f641daf9c/docs/botopia/submission/evidence/v3/invoke-base.jsonl) still lists the button in its projection and returns `decision=ALLOW`, `actionToken=true`. The [fixed probe](https://github.com/dart-technologies/aaos-car-libs/blob/bdc0e09eab9f659d8f90b35ce203034f641daf9c/docs/botopia/submission/evidence/v3/invoke-fix.jsonl) removes it and returns `decision=REFUSE`, `actionToken=false`. Both use the same guest request and simulated driving state. The baseline fields corroborate the permission result, while the review supplies the hidden-control finding.
- **Verification.** The independent re-review approved the revised hardening behavior. This change is separate from the frozen competition build. Neither probe executed a physical action.

## Delivery counts

[The recorded snapshot](https://github.com/dart-technologies/aaos-car-libs/blob/bdc0e09eab9f659d8f90b35ce203034f641daf9c/docs/botopia/submission/METRICS.md) counts 56 delegated sessions, including 49 direct and 7 sub-delegations. This counts sessions, including early exits, regardless of completion. Four agent-found defects were fixed and independently checked. The frozen competition build includes fixes for a missed caller-tag check, acceptance of malformed child lists in Android Automotive OS and a parser that stopped early at a NUL byte. The fourth fix applies the driving restriction to the guest action request. It exists on the separate hardening branch and is outside the frozen build. The human-reported hardening issue is excluded. Zero manual execution steps applies to assurance runs only. People directed the work, handled setup and restarts, contributed an external commit and gave approvals.

## Credits

- Devin otter plushie photograph via Cognition. [Original image](https://pbs.twimg.com/amplify_video_thumb/2098141310645616640/img/nV3fClGJnK27ctMV.jpg) supplied by Dart for this use. [Original Dart logo](https://images.squarespace-cdn.com/content/v1/5560c430e4b006bb686f7392/1432405223185-5EU5ASAJD150VEI86C86/DART.png?format=1500w) supplied by Dart Technologies.
- [Big Buck Bunny](https://peach.blender.org/) © 2008 Blender Foundation, [Creative Commons Attribution 3.0](https://creativecommons.org/licenses/by/3.0/). An excerpt appears inside the recorded interface from 00:49 to the drive transition. Attribution remains on screen throughout the 13-second take. The cockpit image is scaled and the recording's sound is omitted.
- The benchmark uses the original provider assets from [Google](https://www.google.com/images/branding/googlelogo/2x/googlelogo_color_272x92dp.png), [Meta](https://about.meta.com/brand/resources/meta/company-brand/), [OpenAI](https://openai.com/brand/), [SpaceXSI](https://spacexsi.com/legal/brand-guidelines), [Anthropic](https://www.anthropic.com/press-kit), [Cognition](https://devin.ai/brand) and [NVIDIA](https://nvidianews.nvidia.com/multimedia/corporate/nvidia-logos). The [SpaceXSI artwork](https://spacexsi.com/images/brand/spacex-logos-svg.zip) supplies the white SpaceX wordmark for Grok 4.7 Low. The archive uses xAI. The tested configurations and measurements are unchanged. The paired bookend logos use the standalone Cognition symbol. The table retains the provider wordmarks at similar widths with their original proportions. All marks belong to their owners. Their use identifies providers and implies no endorsement.
- [Dart Weather](https://weather.dart.art/) supplied the reference and original cabin artwork. [Lucide](https://lucide.dev/) supplies Navigation, Music, Ev Charger, Cloud Sun, Settings, Wrench, Circle Parking, Car Front, Eye Off and Shield Check. Icon notices follow below.
- Editorial type is [Inter](https://rsms.me/inter/) by Rasmus Andersson, SIL Open Font License 1.1. Original captured interfaces retain their native fonts and colors.
- The approved ElevenLabs Brian narration comes from the [previous master](https://cdn.jsdelivr.net/gh/dart-technologies/aaos-car-libs@bdc0e09eab9f659d8f90b35ce203034f641daf9c/docs/botopia/submission/botopia-polish-105s.mp4). All spoken words come from that recording. No new narration was generated. The English sidecar and burned captions share 28 cues. Cue 12 now ends at 00:38.000 when cue 13 starts.

## Media verification

The finished MP4 has 3,150 frames, 1920 × 1080 progressive video at 30 fps, H.264 High, YUV 4:2:0, BT.709, faststart and 48 kHz stereo AAC. The audio measures −16.7 LUFS integrated and −4.4 dBTP. The film was decoded to the end and all frames were checked against the composition timeline. All 28 captions share the sidecar timing source. The final listening check covered Devin, DICE, ConciergeBench, the demo pauses and the close.

Three incomplete speech sounds in the approved narration were unrelated to the on-screen playback. The edit uses silence from the same recording at 00:45.312–00:45.675, 00:52.651–00:52.736 and 00:56.597–00:56.683, rounded to milliseconds. Those 25 packet replacements from the [earlier cut at e9b6b49](https://cdn.jsdelivr.net/gh/dart-technologies/aaos-car-libs@e9b6b49e138b157cb213ae8e4a504d9aacc87523/docs/botopia/submission/botopia-finish-105s.mp4) are retained.

- At **01:22–01:24**, “Devin” from 00:24.076–00:24.319 replaces “The Product Engineer.” The name begins at 01:23.099. “Found defects” and subsequent speech retain their timing. Cue 24 is the only sidecar change between e9b6b49 and d81fcb0.
- At **01:38**, a local pitch edit lowers the final voiced syllable of “experiences.” The words and ending time remain unchanged.

The two localized edits changed 129 AAC packets between e9b6b49 and d81fcb0. The other 4,794 packets are byte-identical. All packet timestamps and durations match. The encoded track matches the edited audio master in compressed and decoded comparisons. Both four-second bookends remain silent. This picture revision copies all 4,923 AAC packets from the [previous edit](https://cdn.jsdelivr.net/gh/dart-technologies/aaos-car-libs@d81fcb0101d896edd72d3caa85f94d935f0594e6/docs/botopia/submission/botopia-finish-105s.mp4). Every packet hash, timestamp and duration matches, as do the decoded samples and the English SRT.

| Item | SHA-256 |
|---|---|
| Approved fallback MP4 | `884c1a7a59aca0590c09811d7ad47bb0ab2a4175b3ce123b5638e8a7d2244fe8` |
| [Previous finishing pass](https://cdn.jsdelivr.net/gh/dart-technologies/aaos-car-libs@03b44127d1584b36b37967c6ce2569ea0efefe9b/docs/botopia/submission/botopia-finish-105s.mp4) | `96808d2ec64798acf98cccf6e2f066d7678ad26ab61cb7e44e19189d7bb6cb18` |
| [Previous revision](https://cdn.jsdelivr.net/gh/dart-technologies/aaos-car-libs@e9b6b49e138b157cb213ae8e4a504d9aacc87523/docs/botopia/submission/botopia-finish-105s.mp4) | `f30e8daaa72d5436f9aa0a44cec6bcd91282405e507a2ef0b86e9d24ebea4478` |
| [Previous picture edit](https://cdn.jsdelivr.net/gh/dart-technologies/aaos-car-libs@d81fcb0101d896edd72d3caa85f94d935f0594e6/docs/botopia/submission/botopia-finish-105s.mp4) | `6a4920acc83b8b6d0a69e291f893b77f252be3a44f0b3681816f611d676a3303` |
| Revised MP4 | `42ca05fc7951c687526fa7a54e418fa987237a8dcd6af6b7462c08d30fa6b448` |
| Revised AAC extracted as ADTS | `5ec8576dd19ca3a3738dd3ff09e27fa7ac6cc66f94cf054548426963ad5cd229` |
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
