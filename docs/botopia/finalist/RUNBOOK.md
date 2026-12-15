# DICE — finalist AV and demo runbook

**Owner:** Mike. **Deadline:** December 15, 2026, 3 PM ET. **AV:** 5 PM ET at LUME Studios, 393 Broadway, New York (doors 6 PM). No organizer contact or sharing was done from this workspace.

## Files

| File | Use |
| --- | --- |
| [DICE-BOTOPIA-finalist.pptx](DICE-BOTOPIA-finalist.pptx) | Editable 16:9 import; 6 timed slides, 7 backup slides, notes on all 13. |
| [DICE-BOTOPIA-finalist.pdf](DICE-BOTOPIA-finalist.pdf) | Offline static deck; no playback or notes. Keep locally with the MP4s and script. |
| [SPEAKER-NOTES.md](SPEAKER-NOTES.md) | Exact narration, cue times, word counts, evidence boundaries and backup answers. |
| [sessions.md](sessions.md) | Devin API-derived timeline and exact session/PR links; for presenter prep, not for forwarding. |
| [mission-handoff.mp4](media/mission-handoff.mp4) | Slide 2 optional six-second, silent clip from the submitted cut; authentic approved crop, not a fresh browser capture. |
| [cockpit-and-refusal.mp4](media/cockpit-and-refusal.mp4) | Slide 3 optional 20-second, silent clip from the submitted cut; state transition plus separate refusal probe. |
| [Published 105-second cut](https://youtu.be/b199pwJdoIk) | Submitted video; optional full-cut backup, **not** part of the 180-second stage script. |

The PPTX deliberately uses static evidence and ordinary editable slide objects. Embedded PowerPoint video is not dependable on conversion to Google Slides. The two silent clips are separate files; use the PDF/stills and narrate if playback fails. Slide 4 has static authentic log/PR evidence, not a recording of either remediation session. Do not substitute the hardening clip for these competition defects.

## Owner import and access check

1. In the [existing Google Slides deck](https://docs.google.com/presentation/d/1tfE9EPaD4JG8vy4BbHouqFxklc9mI3_QOxZ7wDd7cH0/edit), import all 13 slides from the PPTX and preserve the original theme. Preview before replacing any prior draft. Check Inter, slide order, all slide notes, all active links, and crop/spacing. This workspace did not edit that deck.
2. Upload both MP4s to Drive. If using video, use **Insert → Video → Google Drive** in the existing deck on slides 2 and 3 (or open locally in a prepared window). Place video without obscuring text required for the static fallback; trigger manually. Both clips are intentionally silent; narrate over them. If using the full cut as a fallback, test venue audio with that video.
3. In the authorized presenter account, pre-open exact URLs below. Bookmark each visible message in a stage-safe browser profile, hide sidebars/other tabs and notifications, and review the entire visible viewport for credentials, private infrastructure, customer material and unrelated sessions. Replace slide 2 and 4 cards with cropped, reviewed screenshots if available. If authorized, record short sanitized clips of the two defect sections as optional backups; the supplied log/PR cards are the offline fallback until then.
4. Check permissions on the deck and inserted Drive media from a viewer account with matching access. Confirm links, playback and venue audio in Google Slides presentation mode. Do not open up private Devin sessions, private QNX evidence or Drive permissions to simulate public access. Reviewer links require authorization; never navigate a private page cold on stage.

## Stage cues and fallbacks

| Clock | Action | If it fails |
| --- | --- | --- |
| 0:00–0:15 | Open on the parked cockpit still; give the premise. | PDF slide 1. |
| 0:15–0:45 | Show [Dartbot](https://app.devin.ai/sessions/fe13716444dd46a49816f77ebff78b6c) at Dec 11 17:31:35–17:32:58 UTC, then [AIDV Product Engineer](https://app.devin.ai/sessions/8ba458beec4a44929edbef07077089ca). | Stay on slide 2 log timeline; optional six-second handoff clip; do not stop narration. |
| 0:45–1:30 | Default to recorded cockpit for predictable timing. Parked with playback → simulated driving (playback stops, charger summary stays) → old parked approval rejected in a separate frozen runtime probe. Start the 20-second clip immediately if using it. | Point left to right on slide 3. Do not debug the emulator or run the probe live. |
| 1:30–1:50 | [QNX session](https://app.devin.ai/sessions/13c38f259edc4f1284e6680ed9d6738e), starting at Dec 12 17:55:31 UTC (diagnosis); independent assurance at 18:05:36. [PR #20](https://github.com/dart-technologies/a2ui-qnx/pull/20). | Left card: failed admission check → diagnosis → independently verified fix. |
| 1:50–2:10 | [AAOS session](https://app.devin.ai/sessions/0650814a62d34dc8889e63d9f80a75a1), Dec 12 18:07:13 UTC (regression PR), independent verification 18:11:15. [PR #113](https://github.com/dart-technologies/aaos-car-libs/pull/113). Both findings trace to the [assurance session](https://app.devin.ai/sessions/9a5028128f6340438fbcd82838eb6e13) at Dec 12 17:53:53 UTC. | Right card: malformed child accepted → rejected as malformed → independently verified fix. |
| 2:10–2:45 | Explain the proposed pilot and how to measure it. | Keep the claims to emulator evidence and proposed steps. |
| 2:45–3:00 | Point to the scoped metrics and close. | End before 3:00; appendix only in Q&A. |

If a window is not ready at its cue, switch to its static fallback immediately. Don't spend time loading, authenticating, or scrolling on stage. Only replace the recorded cockpit with a live emulator if the pinned AAOS build is already in the parked DICE charging chapter, playback is ready, the simulated drive transition has been rehearsed, and the presenter can reliably hit 1:30. The refusal remains a separately recorded portable Linux probe; native QNX evidence comes from a separate QEMU run.

## Evidence and credits

- [PR #120](https://github.com/dart-technologies/aaos-car-libs/pull/120) and its frozen [submission metrics](https://github.com/dart-technologies/aaos-car-libs/blob/777ba9c4b30b900c1eeb26f9f8f9b1e9c87dd445/docs/botopia/submission/METRICS.md) and [polished-shot manifest](https://github.com/dart-technologies/aaos-car-libs/blob/777ba9c4b30b900c1eeb26f9f8f9b1e9c87dd445/docs/botopia/submission/EVIDENCE-polish-105s.md).
- 56 is the **Dec 14 16:10 UTC snapshot** of all Product Engineer descendants: 49 direct and 7 sub-delegated; 4 exited early and 6 were still running. The Dec 15 API listing of 50 direct children includes this deck session and does not replace the dated metric.
- 648 attempts: nine configurations × 72 attempts, spanning seven vendors (Meta, Google, Cognition, Anthropic, xAI, NVIDIA, OpenAI). [Archive PR #44](https://github.com/dart-technologies/a2ui-qnx/pull/44) is private; use the public submitted video on stage. Do not combine the separate 25-second lane or the earlier Muse-only runs. The rubric was mixed v2.2/v2.3; timing includes transport and serving; proposals are not observed unsafe UI; not a ranking or certification.
- 3 candidate fixes ([QNX #20](https://github.com/dart-technologies/a2ui-qnx/pull/20), [AAOS #113](https://github.com/dart-technologies/aaos-car-libs/pull/113), [QNX #25](https://github.com/dart-technologies/a2ui-qnx/pull/25)) and 1 separate hardening fix ([QNX #40](https://github.com/dart-technologies/a2ui-qnx/pull/40), not #37; human-reported #39 excluded). Zero manual **execution** steps applies to the [reported assurance workflow](https://github.com/dart-technologies/a2ui-qnx/blob/botopia/assurance/ASSURANCE_REPORT.md), not to direction, setup or approvals.
- Big Buck Bunny © Blender Foundation ([source](https://peach.blender.org/), [CC BY 3.0](https://creativecommons.org/licenses/by/3.0/)); appears in a cropped still and in the muted cockpit excerpt. Fonts: [Inter](https://rsms.me/inter/) (SIL OFL 1.1); native cockpit text is unchanged.

## Rehearsal report / release gate

- **Desk timing:** See [speaker notes](SPEAKER-NOTES.md) for the exact word count and estimated runtime at 130 wpm (excluding navigation). Demonstration media should play under narration, not add to it.
- **GO for an offline rehearsal** with the PDF/stills and the local MP4s. **NO-GO for final delivery until** owner imports/reviews the existing Google Slides deck, verifies view permissions and playback, sanitizes/rehearses all live navigation or commits to static evidence, and completes a stopwatch run in at most 3:00. Test hard cues at 0:45, 1:30, 2:10 and 2:45. No stopwatch rehearsal, live-session rendering, or Google Slides playback was verified here.
- **[VERIFY] before adding any of these:** Approved public source for Dart’s production footprint; approved dated consumption scoped to this effort; comparable human labor inputs for an effort estimate. They are intentionally not claimed on stage.

To rebuild the PPTX and Markdown notes locally: use Python with `python-pptx` 1.0.2 and run `python build_deck.py` from this directory. Export the resulting PPTX with LibreOffice Impress using Inter.
