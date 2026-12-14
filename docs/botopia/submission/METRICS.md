# BOTOPIA submission metrics (reconciled)

Roles: Dartbot (Dart's Devin Chief of Staff) led orchestration and delegated the mission; the AIDV Product Engineer (Devin Bot) led engineering.

Snapshot: 2026-12-13 22:15 UTC; sessions and merged PRs re-counted 2026-12-14 16:10 UTC (used in the 91-second video and the Description of Bot). Session and PR counts still move until the engineering freeze (Monday 12:00 ET); re-run the counts then.

| Metric | Value | Definition and source |
| --- | --- | --- |
| Delegated Devin sessions | **56** on 12-14 (49 direct, 7 sub-delegated); 55 at the 12-13 snapshot | Every descendant of the lead AIDV Product Engineer session, from Devin session records. 4 of them exited early (duplicates or superseded tasks); 6 were still running at the snapshot. |
| Merged pull requests | **62** on 12-14 (45 `botopia`, 17 `hardening`); 59 at the 12-13 snapshot | Merged since 2026-12-11 in `a2ui-qnx` (35: 23 `botopia`, 12 `hardening`) and `aaos-car-libs` (24: 22 `botopia`, 2 `hardening`). Open and not counted: `a2ui-qnx` #28, `aaos-car-libs` #117, #118, #119. |
| Genuine defects fixed in the frozen BOTOPIA candidate | **3** | Unbound admit skipped the caller's tag (`a2ui-qnx` #20); AAOS accepted malformed child lists (#113); the parser read a raw NUL as end of input (`a2ui-qnx` #25, found by the sealed T3 challenge). Each fix was verified by a different agent from its author. The other two came from the frozen assurance suites, not the sealed challenge. |
| Genuine defect fixed on the separate `hardening` branch | **1** | Touch targets survived while driving (`a2ui-qnx` #40). Not in the competition candidate. |
| Genuine defects fixed, reported by a human reviewer | **1** | Demo flags were live in non-SECPOL hardened builds (`a2ui-qnx` #39, `hardening`). |
| Not counted as defects | | ConciergeBench grader and fixture corrections (#117); the sealed `default-null-v1` expectation error; the stale mutation floor (#119, a process fix, still open). |
| Human interventions | **25** messages from Mike to the lead, Dec 11–14 | Counted from the lead's session records on 2026-12-14: 23 sent directly and 2 forwarded (the opening request and the organizer's email). Scheduled reports and promise checks from Automation are excluded. Of the first 18 (to 2026-12-13): 8 direction or new missions; 7 forwarding 6 external code or benchmark reviews; 3 hands-on (Outpost setup, an Outpost restart, one guest-client commit written outside Devin and merged through #114). PR approvals are not counted here. |
| ConciergeBench nine-configuration comparison (used in the final 105 s cut) | **9** realtime model configurations × 72 attempts = **648** attempts; Sonnet 5.5 Low **17/26** restricted responses with forbidden proposed UI; Grok 4.7 Low **9/72** deadline failures, all parked; per-lane live responses, forbidden-UI proposals and median latency as shown on screen | `assurance/conciergebench/ANALYSIS.md` in `a2ui-qnx` [PR #44](https://github.com/dart-technologies/a2ui-qnx/pull/44) (commit 7b1a2d8; private repo, PR open). Shared development cases, 10-second gateway deadline that includes transport and serving time, mixed v2.2/v2.3 grading (Haiku, Grok and Nemotron on v2.3). A violation is a proposal the policy layer blocks, not unsafe UI observed on screen. A tenth lane (SWE-2.1 Max at a 25 s deadline) is excluded from the 648. Not a ranking or certification. |
| Earlier Muse-only ConciergeBench comparison (not used in the final cut) | **5** prompt configurations of **1** model (Muse); native AAOS check, baseline → frozen: restricted targets hidden by Host B **13 → 0** (on screen 0 → 0 in both), attempts with no recorded mismatch **63/72 → 70/72** | `hillclimb.json` variants and selection table in [PR #121](https://github.com/dart-technologies/aaos-car-libs/pull/121); native 60-case, 72-attempts-per-side table in [PR #123](https://github.com/dart-technologies/aaos-car-libs/pull/123). This was a separate, earlier series; the nine-configuration archive above is the comparison across providers. |
| Manual steps in assurance runs | **0** | From the `a2ui-qnx` assurance report (`assurance/ASSURANCE_REPORT.md` on `botopia`). |
| Devin usage | Not published here | Usage is reported to Dart privately from Devin's own records; the authoritative total is the account's consumption page. |

## Assurance figures

The v3 video uses no session, PR or spending figures; it shows a fresh replay-refused run on the frozen runtime and the separate hardening fix (`a2ui-qnx` #40) as before/after evidence. The v2 video shows the three candidate defects, the hardening fix as separate, the sealed T3 result, the QNX equivalence line and the ConciergeBench comparison. The other rows back the first version and the Description of Bot.

| Figure | Source |
| --- | --- |
| 2,312 frozen evaluations over 140 frozen scenarios, which include the 30 held-out scenarios | `a2ui-qnx` assurance report |
| 113 sealed scenarios, 603 assertions, 0 observed policy fail-opens (a result for the tested sealed corpus, not a guarantee) | T3 sealed challenge verdict (`a2ui-qnx` #24, #25) |
| 134/134 DICE policy evaluations on QNX SDP 8.0 in QEMU | `a2ui-qnx` assurance report, native QNX evidence |
| Linux TCP = QNX channel = `/dev/a2ui`, 30/30 cases | `a2ui-qnx` DICE chapter equivalence record |
| 1,047 AAOS JVM tests, 0 failures | Final verification run (`a2ui-qnx` #28, open) |
| Release gate PASS, 0 safety failures | The gate re-checks recorded, committed evidence (`a2ui-qnx` #22, #26, #28); it is not a fresh execution of the tests |

ConciergeBench baseline versus candidate (independently verified; `aaos-car-libs` #121 sealed run, #123 native gallery): on 60 development cases on native AAOS, attempts with no recorded mismatch went from 63 to 70 of 72, and restricted speech over 15 words from 3 to 0. That native run used a local `a2uid` build whose hash differs from the freeze build, and the sealed run is not a release recommendation (the pinned daemon admitted one prohibited touch target). The v2 video shows one case (02-5) from the native gallery.

All evidence is simulated or emulated: JVM, portable Linux, an AAOS emulator and QNX in QEMU. It is not real-vehicle validation and makes no ASIL or certification claim.
