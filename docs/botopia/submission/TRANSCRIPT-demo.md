# BOTOPIA demo video (95 s): transcript

`botopia-demo.mp4`, 1920×1080, 95.0 s, burned-in captions plus an English subtitle track (`botopia-demo.en.srt`). It wraps the 60-second cut (`botopia-60s-v3.mp4`, [TRANSCRIPT.md](TRANSCRIPT.md)) with a Bot introduction and an autonomy section, for the organizer's brief: scope of work, actual outcomes, evidence of autonomy.

| Time | Picture | Audio |
| --- | --- | --- |
| 0:00 | Devin web app, real session: the AIDV Product Engineer thread with its original BOTOPIA mission. 0:04.6: the Devin sidebar zoomed on the Bot's BOTOPIA sessions ("Work split across Devin sessions"). | Narrator: Meet AIDV Product Engineer, a Devin Bot for AI-defined vehicles. Its job: build DICE, an AI car cockpit, and the policy layer that keeps that AI in check. |
| 0:09.4 | The 60-second cut from 0:00 to 0:57 (add 9.4 s to every time in [TRANSCRIPT.md](TRANSCRIPT.md)). | As in TRANSCRIPT.md. |
| 1:06.4 | GitHub, signed out, real page: `aaos-car-libs` pull requests filtered `is:pr is:merged base:botopia`, "Closed 22" highlighted. | Narrator: Every change landed as a pull request: twenty-two merged into the competition branch of this public repo alone. |
| 1:13.0 | GitHub, signed out: `aaos-car-libs` PR #113 ("Fail closed on malformed children in A2uiSurface.projectOne"), highlighting "Found by the continuous assurance loop." and "AIDV Product Engineer opened this PR for Mike". | Narrator: Here, its assurance loop found malformed input getting through, and the Bot opened a fix with regression tests. |
| 1:19.6 | Same PR, end of the timeline: "Devin Review: No Issues Found" and "devin-ai-integration merged commit 354fd4f into botopia · 7 checks passed", highlighted. | Narrator: Devin reviewed it, and merged it once all seven checks passed. |
| 1:23.7 | "What the Bot did · Dec 11–14 · from GitHub and Devin session records / What the Bot delivered": 62 merged pull requests (45 competition build, 17 hardening branch); 56 Devin sessions delegated by the Bot; 4 real defects found and fixed by Devin (3 competition build, 1 hardening branch); 0 manual steps in the assurance runs. Footnote: human input was direction, approvals, machine setup and restarts and one hand-written commit, plus 1 defect reported by a human. | Narrator: Across both repos: sixty-two merged pull requests, fifty-six Devin sessions, four real defects fixed. A person set the direction. |
| 1:32.0 | The 60-second cut from 0:57 to 1:00: "AI proposes. The vehicle decides." and the disclaimer. | Narrator: AI proposes. The vehicle decides. |

GitHub screens are headless-Chrome captures made for this video with no GitHub sign-in, so they show only what the public sees; highlight boxes are editorial.

Counts are from [METRICS.md](METRICS.md): merged PRs into `botopia` and `hardening` since 2026-12-11 in both repositories, and Devin session records for the lead's descendants, re-counted 2026-12-14. Usage and spend are not shown.
