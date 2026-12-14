# BOTOPIA final cut (105 s): grading report

One independent cold-view pass with three viewers, as the beats file requires. Each viewer watched the pinned, signed-out first render (`ff78498`, SHA-256 `95e75aa8…`) with no other context and graded it on the beats-file rubric and hard gates.
Only the specific failed gates were then fixed. There was no other creative change.

## Rubric scores (first render)

| Criterion | Max | Viewer 1 | Viewer 2 | Viewer 3 | Mean |
|---|---|---|---|---|---|
| Narrative and commercial problem | 25 | 23 | 21 | 24 | 22.7 |
| Architecture and benchmark accuracy | 20 | 18 | 17 | 19 | 18.0 |
| Evidence of actual software | 25 | 21 | 18 | 23 | 20.7 |
| Devin autonomy and delivered outcomes | 20 | 18 | 15 | 19 | 17.3 |
| Craft, legibility and sound | 10 | 7 | 8 | 8.5 | 7.8 |
| **Total** | 100 | **87** | **79** | **93.5** | **86.5** |

## Hard gates

| Gate | First render | Fix | Final |
|---|---|---|---|
| Playable public 1–2 min video, about 105 s | Pass (3/3) | — | Pass: 105.0 s, HTTP 200 signed out, byte-identical |
| Authentic emulator footage dominates the demo | Pass (3/3; one viewer called it borderline because 49–53 and 58.8–62 are labelled stills, as the beats require) | — | Pass |
| Model-generated native screen with its request and case ID | Pass (3/3) | — | Pass |
| Uninterrupted parked-to-driving transition | Pass (3/3) | — | Pass |
| Authentic refusal evidence | Pass (3/3) | — | Pass |
| Separate hardening branch identified | Pass (3/3) | — | Pass |
| No secrets, unauthorized disclosures, unlicensed or fabricated assets | Pass (3/3) | — | Pass |
| No production, real-vehicle, certification or zero-human claims | Pass (3/3) | — | Pass |
| Exact benchmark figures with scope notes | Pass (3/3) | — | Pass |
| No unreadable or clipped text | **Fail (3/3):** the closing `}` of both terminal panes was clipped at 82–91 s; the mission excerpt sat off-center with an edge bar at 23–29 and 91–101 s | Panes re-cropped to the full JSON with padding; edge bar trimmed; excerpt left-aligned | Pass |
| No pronunciation errors | **Fail (1/3):** "parked" heard as "part" at 49 s and "But" as "A" at 69 s | Both lines re-voiced with a softer start trim; checked with two offline transcribers (small.en and base.en) | Pass. base.en still hears "Devin" as "Devon"; small.en and all three viewers heard "Devin" |
| Three cold viewers understand problem, architecture, demo, benchmark purpose, roles and result | Pass (3/3; every comprehension answer correct) | — | Pass |

## Notes not acted on

- Viewer 2 asked for "AIDV Product Engineer" in the narration and for the brief pauses in "built, dice" and "The old, approval" to go. The narration is locked, AIDV is not to be spoken, and the commas are what make the offline transcribers hear "dice" and "old" correctly.
- Viewer 2 asked for a literal `superseded-state` caption beside REFUSED. The terminal output already shows `superseded-state`, and the beats file specifies the REFUSED label.
- Viewer 2 noted lower-case "dartbot" in the mission excerpt. That is the authentic capture and is not edited.
