# DICE — finalist AV and demo runbook

**Owner:** Mike. **Deadline:** December 15, 2026, 3 PM ET. **AV:** 5 PM ET at LUME Studios, 393 Broadway, New York (doors 6 PM). No organizer contact or sharing was done from this workspace.

## Files

| File | Use |
| --- | --- |
| [DICE-BOTOPIA-finalist.pptx](DICE-BOTOPIA-finalist.pptx) | Editable 16:9 deck for Google Slides; seven timed slides, two Q&A backups and notes on all nine. |
| [DICE-BOTOPIA-finalist.pdf](DICE-BOTOPIA-finalist.pdf) | Offline static deck; no playback or notes. Keep locally with the MP4s and script. |
| [Original film frames](media/frames/) · [Film contact sheet](media/contact-sheet.png) | One lossless 1920×1080 reference frame per slide, including the film's captions. Not embedded as slides. |
| [Side-by-side comparison](media/editable-comparison.png) | Submitted film frames (left) and rendered editable slides (right). |
| [SPEAKER-NOTES.md](SPEAKER-NOTES.md) | Exact narration, cue times, word counts, evidence boundaries and backup answers. |
| [sessions.md](sessions.md) | Devin API-derived timeline and exact session/PR links; for presenter prep, not for forwarding. |
| [mission-handoff.mp4](media/mission-handoff.mp4) | Slide 2 optional six-second, silent clip from the final cut; separate authentic Devin excerpts, not a fresh browser capture. |
| [cockpit-and-refusal.mp4](media/cockpit-and-refusal.mp4) | Slide 4 optional 20-second, silent clip from the submitted cut; state transition plus separate refusal probe. |
| [Final 105-second cut at `777ba9c4`](https://github.com/dart-technologies/aaos-car-libs/raw/777ba9c4b30b900c1eeb26f9f8f9b1e9c87dd445/docs/botopia/submission/botopia-finish-105s.mp4) | Exact submitted source; optional full-cut backup, **not** part of the 180-second stage script. |

The deck recreates the final film layouts with editable text, shapes, connectors and individual images. Narration subtitles and their divider are omitted; the visible qualifier footers and the closing title are editable. Text inside the original AAOS and Devin captures, or inside logos, remains part of those images. If playback fails, use the PDF and [driving](media/driving.png) and [refusal](media/frames/09-refusal.png) stills. Slide 5 shows the four-defect overview; its fourth row is from a separate hardening branch. The competition log and PR evidence are in the notes and below.

## Owner import and access check

1. Upload the PPTX to Drive and open with Google Slides, or use **File → Import slides → Upload** in the [existing deck](https://docs.google.com/presentation/d/1tfE9EPaD4JG8vy4BbHouqFxklc9mI3_QOxZ7wDd7cH0/edit). Import all nine slides and keep the source 16:9 size. PowerPoint is not required. Check slide order and presenter notes, then select a headline or qualifier to confirm it is editable. If Slides substitutes a font, select Inter from its font picker and check line lengths against the PDF. This workspace did not edit or verify that Google Slides deck.
2. If using video, upload the separate MP4s and use **Insert → Video → Google Drive** on slides 2 and 4, or pre-open locally. Trigger manually and narrate over the silent clips. If using the full cut as a fallback, test venue audio with that video.
3. In the authorized presenter account, pre-open exact URLs below. Bookmark each visible message in a stage-safe browser profile, hide sidebars/other tabs and notifications, and review the entire visible viewport for credentials, private infrastructure, customer material and unrelated sessions. Keep screenshots and URL lists off the stage slides. If authorized, record short sanitized clips of the two defect sections as optional backups; the notes and PDF title card support the spoken fallback.
4. Check permissions on the deck and inserted Drive media from a viewer account with matching access. Confirm links, playback and venue audio in Google Slides presentation mode. Do not open up private Devin sessions, private QNX evidence or Drive permissions to simulate public access. Reviewer links require authorization; never navigate a private page cold on stage.

## Stage cues and fallbacks

| Clock | Action | If it fails |
| --- | --- | --- |
| 0:00–0:15 | **1 · DICE.** Set up the problem on the submitted cover. | PDF slide 1. |
| 0:15–0:45 | **2 · The mission.** Show [Dartbot](https://app.devin.ai/sessions/fe13716444dd46a49816f77ebff78b6c) at Dec 11 17:31:35–17:32:58 UTC, then [AIDV Product Engineer](https://app.devin.ai/sessions/8ba458beec4a44929edbef07077089ca). | Stay on the original mission frame; optional six-second handoff clip. Keep speaking. |
| 0:45–0:58 | **3 · Architecture.** Point to vehicle state entering the independent policy layer. | State the model/vehicle distinction and advance. |
| 0:58–1:30 | **4 · The cockpit.** Start the 20-second clip under narration: parked with playback → simulated driving (playback stops, charger summary stays) → old approval rejected in a separate frozen runtime probe. | Show the parked frame and narrate the transition/refusal, or use the pre-opened stills. Do not run the probe live. |
| 1:30–1:50 | **5 · Devin challenged its own work.** Use the first row, then show the competition [QNX session](https://app.devin.ai/sessions/13c38f259edc4f1284e6680ed9d6738e), Dec 12 17:55:31 UTC (diagnosis); independent assurance at 18:05:36. [PR #20](https://github.com/dart-technologies/a2ui-qnx/pull/20). | Narrate failed admission check → diagnosis → independently verified fix. |
| 1:50–2:10 | **5, continued.** Use the second row, then show the [AAOS session](https://app.devin.ai/sessions/0650814a62d34dc8889e63d9f80a75a1), Dec 12 18:07:13 UTC (regression PR), independent verification 18:11:15. [PR #113](https://github.com/dart-technologies/aaos-car-libs/pull/113). Both findings trace to the [assurance session](https://app.devin.ai/sessions/9a5028128f6340438fbcd82838eb6e13) at Dec 12 17:53:53 UTC. | Narrate malformed child accepted → rejected as malformed → independently verified fix. State that the fourth row is separate hardening only. |
| 2:10–2:25 | **6 · ConciergeBench.** Say what the aggregate measures without reading the table. | Keep to development cases, proposal findings, and the stated deadline. |
| 2:25–3:00 | **7 · Reuse the safeguards.** Explain the proposed pilot, then deliver the closing paragraph without advancing. | Keep claims to emulator evidence and proposed steps. End before 3:00; slides 8–9 are Q&A. |

If a window is not ready at its cue, switch to its static fallback immediately. Don't spend time loading, authenticating, or scrolling on stage. Only replace the recorded cockpit with a live emulator if the pinned AAOS build is already in the parked DICE charging chapter, playback is ready, the simulated drive transition has been rehearsed, and the presenter can reliably hit 1:30. The refusal remains a separately recorded portable Linux probe; native QNX evidence comes from a separate QEMU run.

## Evidence and credits

- [PR #120](https://github.com/dart-technologies/aaos-car-libs/pull/120), its frozen [submission metrics](https://github.com/dart-technologies/aaos-car-libs/blob/777ba9c4b30b900c1eeb26f9f8f9b1e9c87dd445/docs/botopia/submission/METRICS.md), and the [final-cut shot and credit manifest](https://github.com/dart-technologies/aaos-car-libs/blob/777ba9c4b30b900c1eeb26f9f8f9b1e9c87dd445/docs/botopia/submission/EVIDENCE-finish-105s.md).
- 56 is the **Dec 14 16:10 UTC snapshot** of all Product Engineer descendants: 49 direct and 7 sub-delegated; 4 exited early and 6 were still running. The Dec 15 API listing of 50 direct children includes this deck session and does not replace the dated metric.
- 648 attempts: nine configurations × 72 attempts, spanning seven vendors (Meta, Google, Cognition, Anthropic, xAI, NVIDIA, OpenAI). [Archive PR #44](https://github.com/dart-technologies/a2ui-qnx/pull/44) is private; use the public submitted video on stage. Do not combine the separate 25-second lane or the earlier Muse-only runs. Mixed v2.2/v2.3 grading; timing includes transport and serving. The displayed ordering reflects this benchmark only, not a universal model or safety ranking. Proposals are not observed unsafe UI; no certification claim.
- 3 candidate fixes ([QNX #20](https://github.com/dart-technologies/a2ui-qnx/pull/20), [AAOS #113](https://github.com/dart-technologies/aaos-car-libs/pull/113), [QNX #25](https://github.com/dart-technologies/a2ui-qnx/pull/25)) and 1 separate hardening fix ([QNX #40](https://github.com/dart-technologies/a2ui-qnx/pull/40), not #37; human-reported #39 excluded). Zero manual **execution** steps applies to the [reported assurance workflow](https://github.com/dart-technologies/a2ui-qnx/blob/botopia/assurance/ASSURANCE_REPORT.md), not to direction, setup or approvals.
- Big Buck Bunny © Blender Foundation ([source](https://peach.blender.org/), [CC BY 3.0](https://creativecommons.org/licenses/by/3.0/)); appears in a cropped still and in the muted cockpit excerpt. Devin otter plushie photo via Cognition, supplied by Mike. Fonts: [Inter](https://rsms.me/inter/) (SIL OFL 1.1); native cockpit text is unchanged.

## Q&A without advancing the deck

Use backup **8** for the recorded live-generation comparison and **9** for the stale approval refusal. Revisit slide **6** for benchmark details or slide **3** for architecture. For everything else, stay on the close card and answer from these prompts:

- **Defects:** The assurance suites uncovered the tag and malformed-child issues. A sealed challenge uncovered the raw NUL parser issue. Different agents verified each competition fix; the fourth fix was on hardening only, and the separate human-reported fix is excluded.
- **Autonomy:** Mike set the mission and constraints and retained direction and approvals. Dartbot delegated; the Product Engineer coordinated engineering and verification. People also helped with setup. Zero manual steps is only execution of the reported assurance workflow.
- **Pilot:** Start parked and agree thresholds up front. Compare task completion, deadline performance, integration effort and blocking-policy regressions against the existing fixed-screen experience. If the results support it, extend the same safeguards to more features and programs. No partner has been claimed as committed.
- **Safety:** Simulation and emulation are not road validation. An OEM would need trustworthy vehicle signals, testing on the target, vehicle-specific distraction validation, and applicable cybersecurity, functional safety and homologation work. No ASIL or certification claim.
- **Economics:** Report the observed prototype and independent assurance workflow, not unpublished usage numbers or speculative savings. Compare implementation, review, setup and reruns against the same acceptance criteria and account for tooling costs. No approved consumption total or measured manual baseline accompanies this deck.

## Rehearsal report / release gate

- **Desk timing:** See [speaker notes](SPEAKER-NOTES.md) for the exact word count and estimated runtime at 130 wpm (excluding navigation). Demonstration media should play under narration, not add to it.
- **GO for an offline rehearsal** with the PDF/PNGs and the local MP4s. **NO-GO for final delivery until** owner imports/reviews the existing Google Slides deck, verifies view permissions and playback, sanitizes/rehearses all live navigation or commits to static evidence, and completes a stopwatch run in at most 3:00. Test hard cues at 0:45, 0:58, 1:30, 2:10 and 2:25. No stopwatch rehearsal, live-session rendering, or Google Slides playback was verified here.
- **[VERIFY] before adding any of these:** Approved public source for Dart’s production footprint; approved dated consumption scoped to this effort; comparable human labor inputs for an effort estimate. They are intentionally not claimed on stage.

To rebuild the PPTX, PDF, comparison sheet and Markdown notes locally, install LibreOffice Impress, Inter, `python-pptx`, `pymupdf` and Pillow, then run `python build_deck.py` from this directory. [editable_layouts.py](editable_layouts.py) reconstructs the layouts from the reference frames and crops each photo, mark or screenshot separately. The close uses the [original Dart Weather cabin](https://weather.dart.art/media/cabin-wide-1-2x.webp) behind the separate cockpit and title. The [timestamp manifest](SPEAKER-NOTES.md) links the original decoded RGB PNGs from `docs/botopia/submission/botopia-finish-105s.mp4` at `777ba9c4b30b900c1eeb26f9f8f9b1e9c87dd445`. The MP4 SHA-256 is `67e7b1b7042a9c74c1e8d5407b391bf90f3334e9617e72b7c185e07e5c2dabaa`. The older `botopia-polish-105s.mp4` is a fallback, not the slide source.
