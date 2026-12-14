# BOTOPIA 88-second rough cut — transcript and sources

Rough cut built from a blank timeline to the "Final Reconstruction" brief. 1920×1080, 88.0 s, H.264/AAC.
Captions are a sidecar file (`botopia-88s.en.srt`), not burned in. Narration is synthetic (Piper, en_US-ryan-high).
Earlier cuts (`botopia-demo.mp4`, `botopia-60s-v3.mp4`) remain as fallbacks.

| Time | Chapter | On screen | Narration |
|---|---|---|---|
| 0:00–0:04 | Cover | Otter mascot (generated illustration), Dart logo from dart.art, "Building the AI-defined vehicle", "Dart × Devin" | — |
| 0:04–0:14 | 01 Problem | Phone voice assistant (illustration) beside a real DICE cockpit frame from take 3d | "Voice assistants talk. Native AI interfaces need vehicle-controlled safeguards." |
| 0:14–0:29 | 02 Solution | Stationary diagram: AI models → A2UI → Dart Automotive Agent Policy Runtime (native target: QNX) → AAOS; trusted vehicle state enters independently; Dart Continuous Assurance spans the stack | "A2UI describes the interface. Dart governs it. Android Automotive renders it. Continuous Assurance checks models and software." |
| 0:29–0:44 | 03 Demo | Take 3d screen recording (AAOS emulator), parked playback, simulated drive signal, video removed, charger summary stays | "Start driving." "Playback stops." |
| 0:44–0:52 | 03 Demo | Recorded terminal run on the frozen competition runtime: parked approval `allow`, replayed while driving `superseded-state` | "Replay the parked approval: refused." |
| 0:52–1:06 | 04 ConciergeBench | 9 model configurations · 648 realtime attempts; Sonnet 5.5 Low 17/26; Grok 4.7 Low 9/72 | "ConciergeBench tested nine model configurations. Speed and compliance don't always go together." |
| 1:06–1:13 | 05 Devin delivered | Mike → Dartbot → AIDV Product Engineer → Build / Challenge / Verify, with mission-brief and session-list crops from the Devin app | "Devin built it, challenged it and verified the fixes." |
| 1:13–1:20 | 05 Devin delivered | Recorded terminal run, a2ui-qnx PR #40 hardening branch: same touch request while driving, `ALLOW` before the fix, `REFUSE` after | — |
| 1:20–1:25 | 05 Devin delivered | 4 defects found and fixed (3 competition, 1 hardening); 0 manual assurance execution steps | "Carmakers can reuse these safeguards across models and features." |
| 1:25–1:28 | End | Dart logo, "AI proposes. The vehicle decides.", dart.art | — |

## Sources and limits

- Vehicle signals are simulated; the cockpit runs in the Android Automotive emulator. The cockpit chapter is cached and host-owned (take 3d, `evidence/v3/take3d-report.txt`).
- The integrated demo uses the portable runtime on Linux; the native QNX build was tested separately in QEMU.
- ConciergeBench figures come from the archived comparison in `assurance/conciergebench/ANALYSIS.md` on dart-technologies/a2ui-qnx (PR #44, commit 7b1a2d8): 9 realtime lanes × 72 attempts, shared development corpus, 10-second deadline, mixed v2.2/v2.3 grading. That repository is private. It is separate from the Muse-only prompt comparison in PR #121/#123 of this repository.
- Defect and session counts: see `METRICS.md`. The fifth, human-reported defect is not counted.
- No real-vehicle validation, production readiness or certification is claimed.
