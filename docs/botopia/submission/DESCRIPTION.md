# Description of Bot (draft for the BOTOPIA form)

Draft only. Mike reviews and submits; nothing has been submitted.

> Dart's AIDV Product Engineer is a Devin Bot that autonomously builds and assures AI-defined in-car experiences. For BOTOPIA, one lead agent delegated work to 55 Devin sessions, on cloud VMs and two hardware Outposts (an Android Automotive emulator on a Mac mini, QNX SDP 8.0 in QEMU on Linode), and merged 59 pull requests across two repositories. It built DICE, a voice concierge whose agent-generated A2UI renders as native AAOS car UI, governed by an independent C++ policy runtime that also runs natively on QNX: when the car moves, video, lists and touch targets are stripped and stale tokens are refused. Its Continuous Assurance loop (2,312 frozen evaluations, a 603-assertion sealed challenge with zero observed policy fail-opens, native QNX checks and a release gate) found genuine defects: three fixed in the frozen candidate and a fourth on a separate hardening branch, each fixed by one agent and verified by another. Vehicle signals are simulated; no vehicle validation or safety certification is claimed.

162 words. Every figure is reconciled in [METRICS.md](METRICS.md).
