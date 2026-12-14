# BOTOPIA demo video (91 s): transcript

`botopia-demo.mp4`, 1920×1080, 91.4 s, burned-in captions plus an English subtitle track (`botopia-demo.en.srt`). It wraps the 60-second cut (`botopia-60s-v3.mp4`, [TRANSCRIPT.md](TRANSCRIPT.md)) with a Bot introduction and an autonomy section, for the organizer's brief: scope of work, actual outcomes, evidence of autonomy.

| Time | Picture | Audio |
| --- | --- | --- |
| 0:00 | Devin web app, real session: the AIDV Product Engineer thread with its original BOTOPIA mission ("Devin Bot · AIDV Product Engineer / The mission it was given"). 0:04.6: the Devin sidebar zoomed on the Bot's BOTOPIA sessions ("Work split across Devin sessions"). | Narrator: Meet AIDV Product Engineer, a Devin Bot. Its job: build an AI-generated car cockpit, and the policy layer that keeps that AI in check. |
| 0:09.4 | The 60-second cut from 0:00 to 0:57 (add 9.4 s to every time in [TRANSCRIPT.md](TRANSCRIPT.md)). | As in TRANSCRIPT.md. |
| 1:06.4 | Devin settings, Outposts page, real: `dart-aaos-m2` (macOS) and `dart-qnx-linode` (Linux) ("Devin runs on our own machines"). | Narrator: The Bot ran this project itself, delegating work to Devin sessions on our own Mac mini and QNX machines. |
| 1:13.0 | Real Devin review session approving `a2ui-qnx` #25 ("Independent review / A second Devin approves the fix"). | Narrator: A separate Devin session reviewed each fix before it merged. |
| 1:16.8 | "What the Bot did · Dec 11–14 · from GitHub and Devin session records": 62 merged pull requests (45 competition build, 17 hardening branch); 56 Devin sessions delegated by the Bot; 4 real defects found and fixed by Devin (3 competition build, 1 hardening branch); 0 manual steps in the assurance runs. Footnote: human input was direction, approvals, machine setup and restarts and one hand-written commit, plus 1 defect reported by a human. | Narrator: Sixty-two pull requests merged, four real defects found and fixed, and zero manual steps in the assurance runs. A person set the direction and approved; Devin did the engineering. |
| 1:28.4 | The 60-second cut from 0:57 to 1:00: "AI proposes. The vehicle decides." and the disclaimer. | Narrator: AI proposes. The vehicle decides. |

Counts are from [METRICS.md](METRICS.md): merged PRs into `botopia` and `hardening` since 2026-12-11 in both repositories, and Devin session records for the lead's descendants, re-counted 2026-12-14. Usage and spend are not shown.
