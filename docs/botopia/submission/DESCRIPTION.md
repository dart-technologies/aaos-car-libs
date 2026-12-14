# Description of Bot (draft for the BOTOPIA form)

Draft only. Mike reviews and submits; nothing has been submitted.

> Dart's AIDV Product Engineer is a Devin Bot with one job: build an AI-generated car cockpit, and the deterministic policy layer that controls what that AI may show or do. From Dec 11 to 14 it planned the work and delegated it to 56 Devin sessions, on cloud VMs and our own Outposts (an Android Automotive emulator on a Mac mini, QNX SDP 8.0 in QEMU on Linode). It produced DICE, a voice concierge whose model-written A2UI screens render as native Android Automotive UI, checked by an independent C++ policy runtime that also runs natively on QNX: when driving starts, video and touch targets are removed and stale parked approvals are refused. Its assurance loop (2,312 frozen evaluations over 140 scenarios, a 603-assertion sealed challenge with zero observed policy fail-opens in that corpus, native QNX checks) surfaced 4 real defects; Devin fixed each and a separate Devin session verified the fix. 62 pull requests merged; human input was direction, approvals and Outpost setup. Vehicle signals are simulated; no vehicle validation or certification is claimed.

174 words. It answers the judging points in order: scope (the job), outcomes (what it produced) and autonomy (sessions, merged PRs, human input). Every figure is reconciled in [METRICS.md](METRICS.md).
