# BOTOPIA polished cut (105 s): grading report

One independent cold-view pass with three viewers of the exact pinned revision `8ec3baf` (SHA-256 `8a86f21f…`), signed out, with no other context. Each viewer verified the hash, read frames at 1080p, decoded and transcribed the audio, and graded on the beats-file rubric and hard gates.
Only the failed gates were then fixed (revision below). No other creative change. Scores are reported as given; nothing is carried forward from earlier cuts.

## Rubric scores (`8ec3baf`)

| Criterion | Max | Viewer 1 | Viewer 2 | Viewer 3 | Mean |
|---|---|---|---|---|---|
| Narrative and commercial problem | 25 | 19 | 20 | 21 | 20.0 |
| Architecture and benchmark accuracy | 20 | 15 | 16 | 16 | 15.7 |
| Evidence of actual software | 25 | 17 | 19 | 20 | 18.7 |
| Devin autonomy and delivered outcomes | 20 | 14 | 15 | 14.5 | 14.5 |
| Craft, legibility and sound | 10 | 6.5 | 7.5 | 8.5 | 7.5 |
| **Total** | 100 | **71.5** | **77.5** | **80** | **76.3** |

For comparison, the fallback cut (`9ca1e16`, first render `ff78498`) scored a mean of 86.5 from a different set of three viewers with a different prompt; the two means are not a controlled comparison.

## Hard gates

| Gate | `8ec3baf` | Fix | After fix |
|---|---|---|---|
| Playable public video, about 105 s | Pass (3/3) | — | 105.0 s, HTTP 200 signed out, byte-identical |
| Authentic emulator footage dominates the demo | Pass (3/3; viewer 1 borderline: 14.5 s continuous take of a 26 s chapter) | — | Unchanged |
| Model-generated native screen with request and case ID | Pass (3/3) | — | Unchanged |
| Uninterrupted parked-to-driving transition | Pass (3/3) | — | Unchanged |
| Authentic refusal evidence | Pass (3/3) | — | Unchanged |
| Separate hardening branch identified | Pass (3/3) | — | Unchanged |
| No secrets, unauthorized disclosures, unlicensed or fabricated-looking assets | **Fail (3/3):** Big Buck Bunny in the cockpit take has no CC BY credit; viewers 1 and 2 read the plushie as an unsourced "teddy bear" | Footer credit "Big Buck Bunny © Blender Foundation, CC BY 3.0" at 49–62 s; plushie captioned "The Devin otter plushie · photo via Cognition" | Fixed; not re-reviewed |
| No production, real-vehicle, certification or zero-human claims | Pass (3/3) | — | Unchanged |
| Benchmark figures with scope notes, no ranking | Pass (3/3; all noted the orange call-outs invite comparison) | — | Unchanged (the call-outs are the two figures the brief requires) |
| No unreadable or clipped text | **Fail (1/3):** viewer 2: 9–11 px sub-labels inside native screenshots at 4–23 s and 43–49 s, and the upscaled Devin report at 91–98 s. Viewers 1 and 3 passed it as marginal | Devin report typeset verbatim at 40 px and labelled "verbatim" | Report fixed. Native screenshots are already at the maximum width of their panels and stay as recorded |
| No pronunciation errors | **Fail (1/3):** viewer 1, by transcription: "Devin" at 24 s heard "Devon"/"dev in"; "ConciergeBench" at 73.5 s heard "Concierge Benj". Viewers 2 and 3 passed it, noting "Devin" is soft | "ConciergeBench" line re-voiced; small.en and medium.en both hear "Concierge Bench" | "ConciergeBench" fixed. "Devin" not fixed: 36 further takes, including explicit ARPAbet /D EH1 V IH0 N/ renders, were all transcribed "Devon", "dev in" or similar, so the transcribers cannot settle it |
| Comprehension of problem, architecture, demo, benchmark purpose, roles, result | Pass (3/3) | — | Unchanged |

## Notes not acted on

- Fill the silences, start narration at 0 s, add a commercial line on the end card: the narration is locked and the brief says not to fill silence.
- Show the request being sent and the probe running live: no such recording exists, and fabricated typing is excluded.
- Cut the benchmark table to two or three rows or add a legend: Mike asked for KPIs across all nine configurations.
- Viewer 1 noted "Target" brand tiles at 4–23 s: they are the authentic native screen for case 06-1.

## Paired comparison of the pinned revisions (fresh viewers)

Three new cold viewers each scored both pinned cuts on the same rubric and gates, labelled only "Cut A" and "Cut B", with the viewing order varied (viewer 2 watched B first). All verified both hashes.
Cut A = polished cut @ `bdc0e09` (SHA-256 `884c1a7a…`). Cut B = fallback @ `9ca1e16` (SHA-256 `a93c609b…`). Neither cut was changed after this pass.

| Criterion | Max | A: V1 | A: V2 | A: V3 | **A mean** | B: V1 | B: V2 | B: V3 | **B mean** |
|---|---|---|---|---|---|---|---|---|---|
| Narrative and commercial problem | 25 | 20 | 21 | 21 | 20.7 | 19.5 | 20.5 | 20.5 | 20.2 |
| Architecture and benchmark accuracy | 20 | 17 | 17.5 | 17 | 17.2 | 15.5 | 15 | 16 | 15.5 |
| Evidence of actual software | 25 | 21 | 20 | 20 | 20.3 | 18 | 15 | 17 | 16.7 |
| Devin autonomy and delivered outcomes | 20 | 16.5 | 16 | 16.5 | 16.3 | 14.5 | 15 | 14.5 | 14.7 |
| Craft, legibility and sound | 10 | 7 | 8.5 | 8.5 | 8.0 | 7 | 7.5 | 8 | 7.5 |
| **Total** | 100 | **81.5** | **83** | **83** | **82.5** | **74.5** | **73** | **76** | **74.5** |

All three viewers would submit Cut A.

| Gate | Cut A | Cut B |
|---|---|---|
| Emulator footage dominates the demo | Pass 2/3. V3 fails it narrowly: 13 s continuous take of a 26 s chapter | **Fail 3/3**: about 2–6 s of moving footage; the rest are labelled stills |
| Assets credited and licensed | Pass 3/3 | **Fail 3/3**: no Big Buck Bunny CC BY credit, no photo credit |
| Pronunciation | Pass 2/3. V1 fails both cuts because it could not listen by ear; its transcriber heard "Devin" as "Devon" in A at 0:24 | Pass 2/3 (same V1 caveat); V2 and V3 noted the pauses in "built, DICE" and "The old, approval" |
| All other gates | Pass 3/3 | Pass 3/3 |

The earlier 86.5 for the fallback came from a different viewer set and prompt, which passed the emulator-footage and asset gates; this paired pass did not.
