# BOTOPIA submission package

| File | What it is |
| --- | --- |
| [botopia-demo.mp4](botopia-demo.mp4), [botopia-demo.en.srt](botopia-demo.en.srt), [TRANSCRIPT-demo.md](TRANSCRIPT-demo.md) | **Current** 115-second video for the organizer’s 1–2 minute brief: the Bot and its job, the 60-second product story, with the policy refusals shown as live terminal runs, then an autonomy section with real signed-out GitHub pages (merged PRs, one defect from discovery to Devin merge) and re-counted totals, a ConciergeBench result from the native cockpit, and the closing line |
| [botopia-60s-v3.mp4](botopia-60s-v3.mp4) | 60-second cut, kept as a fallback ("AI proposes. The vehicle decides."), 1920×1080, H.264/AAC, burned-in captions plus an English subtitle track |
| [botopia-60s-v3.en.srt](botopia-60s-v3.en.srt) | Captions for the current video |
| [TRANSCRIPT.md](TRANSCRIPT.md) | Transcript, audio description and the source of every shot |
| [botopia-60s-v3-contact-sheet.png](botopia-60s-v3-contact-sheet.png) | Twelve frames from the current video |
| [evidence/v3/](evidence/v3/) | Take 3d report and MediaSession dumps, live probes, terminal captures and outputs behind the policy shots |
| [botopia-60s-v2.mp4](botopia-60s-v2.mp4), [botopia-60s-v2.en.srt](botopia-60s-v2.en.srt), [TRANSCRIPT-v2.md](TRANSCRIPT-v2.md) | Product-led recut, kept as a fallback |
| [botopia-60s.mp4](botopia-60s.mp4), [botopia-60s.en.srt](botopia-60s.en.srt), [TRANSCRIPT-v1.md](TRANSCRIPT-v1.md) | First version, kept as a fallback |
| [METRICS.md](METRICS.md) | Reconciled metrics and their sources |
| [DESCRIPTION.md](DESCRIPTION.md) | Draft "Description of Bot" for the form |

Demo Link (plays inline, no sign-in, pinned to the commit): https://cdn.jsdelivr.net/gh/dart-technologies/aaos-car-libs@ba190f672f75f6edda621fff3d440e9deffc159a/docs/botopia/submission/botopia-demo.mp4 (115 seconds). 60-second fallback: https://cdn.jsdelivr.net/gh/dart-technologies/aaos-car-libs@81babebfdf274f7a309bbfaa97d2c7607fb3bb97/docs/botopia/submission/botopia-60s-v3.mp4. The same bytes are at the raw GitHub URL for that commit, which browsers download rather than play.

Cockpit footage is AAOS emulator recordings with simulated vehicle signals and cached DICE turns; in v3 one uninterrupted take (3d) runs the real DICE voice turn, then reopens the chapter with the in-app case-picker intent so its video can play, with the take's own car audio. The v3 policy shots come from runs of the `a2ui-qnx` daemon made for the video, and its QNX panel is a terminal capture of recorded release-gate logs from the native QNX build in QEMU; the touch-target fix shown there is on the separate `hardening` branch, not in the frozen candidate. Earlier versions also use Devin interface recordings from the Mac mini Outpost, captured replies, test output, a PR diff and review text. Nothing is real-vehicle validation, and no ASIL or safety certification is claimed.
