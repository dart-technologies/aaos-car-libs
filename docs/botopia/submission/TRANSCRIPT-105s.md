# BOTOPIA final cut: DICE (105 s) transcript

Locked narration from `botopia_final_beats.json`, read by a neutral TTS voice. Cover (0–4 s) and end card (101–105 s) are silent.
Captions are burned in; the sidecar is `botopia-final-105s.en.srt`.

| Time | Chapter | On screen | Narration |
|---|---|---|---|
| 0:00–0:04 | Cover | DICE: The generative car concierge. Probabilistic UI. Deterministic policy. Devin otter plushie, Dart logo. | (silent) |
| 0:04–0:23 | 01 · Problem | Beyond predefined screens. Hand-coded experiences (illustration) vs. composed around intent (recorded native AAOS screen, case 06-1). | Generative AI can free the car concierge from predefined screens. But automakers need to control what drivers can see and do, regardless of what AI generates. Without reusable safeguards, every new experience creates another engineering and validation burden. |
| 0:23–0:29 | 02 · Solution | The mission: Dart → Dartbot (Autonomous Chief of Staff) → AIDV Product Engineer (Devin Bot). Mission thread excerpt, forwarded by dartbot. | We tasked Dartbot, our autonomous Chief of Staff, with solving this. |
| 0:29–0:43 | 02 · Solution | Architecture: driver intent → probabilistic generation (foundation models → A2UI) → Dart Automotive Agent Policy Runtime (portable runtime · QNX native target) → native HMI on Android Automotive OS. Trusted vehicle state enters policy independently. Dart Continuous Assurance alongside. | Devin's Product Engineer built DICE. AI composes native interfaces, while Dart's independent policy runtime determines what's permissible. Continuous Assurance evaluates the intelligence and safeguards as they evolve. |
| 0:43–0:49 | 03 · Demo | Recorded model-generated native AAOS result, case 01-1: "How long from Hudson Yards to Queens Center if I add the Court Square Diner stop?" | Here's that separation in action. |
| 0:49–1:02 | 03 · Demo | Recorded cached DICE chapter, AAOS emulator, simulated vehicle state. Parked still → uninterrupted 1× take (parked playback → simulated driving; video removed, charger summary stays) → driving still. | While parked, DICE presents entertainment and charging options. Start driving, and playback stops. Useful information remains. |
| 1:02–1:09 | 03 · Demo | Frozen competition runtime probe: parked admit `allow`; replayed parked admit `superseded-state`. REFUSED. | The old approval is refused. |
| 1:09–1:22 | 04 · ConciergeBench | 9 model configurations · 648 realtime attempts · Sonnet 17/26 restricted responses with forbidden proposed UI · Grok 9/72 deadline failures. Shared development cases, 10-second gateway deadline, mixed v2.2/v2.3 grading. | But different models behave differently. The Product Engineer built ConciergeBench to evaluate them against shared automotive requirements. |
| 1:22–1:31 | 05 · Delivered | Devin challenged its own work: independent review "REQUEST CHANGES; do not merge." Same guest request while driving on the separate hardening branch: ALLOW → REFUSE. | Devin also discovered defects, delegated fixes and independently verified them. |
| 1:31–1:41 | 05 · Delivered | Mission delivered: DICE, Policy Runtime, ConciergeBench. 4 defects fixed (3 competition + 1 hardening). 0 manual assurance execution steps; human direction, setup and approvals remain. | Dartbot delivered a working concierge prototype and reusable infrastructure for introducing new automotive experiences. |
| 1:41–1:45 | End card | Generate new experiences. Reuse the safeguards. DART × DEVIN · dart.art | (silent) |

Scope: prototype; simulated vehicle signals; AAOS emulator; integrated demo on the portable Linux runtime; native QNX tested separately in QEMU; no real-vehicle, production or certification claim.
Sources and clip in/out points are in `EVIDENCE-105s.md`.
