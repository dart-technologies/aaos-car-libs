# BOTOPIA polished cut: DICE (105 s) transcript

The approved 105-second narrative with Mike's four authorized phrase changes, voiced by an ElevenLabs stock voice ("Brian", `eleven_multilingual_v2`). Cover (0–4 s) and end card (101–105 s) are silent.
Captions are burned in; the sidecar is `botopia-polish-105s.en.srt`. The previous final cut (`botopia-final-105s.mp4` @ 9ca1e16) is the ready-to-submit fallback.

| Time | Chapter | On screen | Narration |
|---|---|---|---|
| 0:00–0:04 | Cover | Dart logo lockup, DART × DEVIN · BOTOPIA NYC. DICE: The generative car concierge. Probabilistic UI. Deterministic policy. Devin otter plushie (captioned). | (silent) |
| 0:04–0:23 | 01 · Problem | Beyond predefined screens. Hand-coded experiences (illustration) vs. composed around intent (recorded native AAOS screen, case 06-1). | Generative AI can free the car concierge from predefined screens. But automakers need to control what drivers can see and do, regardless of what AI generates. Without reusable safeguards, every new experience creates another engineering and validation burden. |
| 0:23–0:29 | 02 · Solution | The mission: Dart → Dartbot (Devin Chief of Staff · delegates) → AIDV Product Engineer (Devin Bot · engineering lead). Mission thread excerpt, forwarded by dartbot. | Dartbot, our Devin Chief of Staff, delegated the mission to the Product Engineer. |
| 0:29–0:43 | 02 · Solution | Architecture: driver intent → probabilistic generation → Dart Automotive Agent Policy Runtime (portable runtime · QNX native target) → native HMI on Android Automotive OS. Trusted vehicle state enters policy independently. Dart Continuous Assurance alongside. | The result is DICE. AI composes native interfaces, while Dart's independent policy runtime determines what's permissible. Continuous Assurance evaluates the intelligence and safeguards as they evolve. |
| 0:43–0:49 | 03 · Demo | Recorded model-generated native AAOS results, case 03-4, parked and moving (simulated): "How far away is the charger in the Queens Center preview?" | Here's that separation in action. |
| 0:49–1:02 | 03 · Demo | One uninterrupted 1× take of the recorded cached DICE chapter: parked video playback, simulated drive at 0:54.9, video removed, charger summary stays. Footer credits Big Buck Bunny (CC BY 3.0). | While parked, DICE presents entertainment and charging options. Start driving, and playback stops. Useful information remains. |
| 1:02–1:09 | 03 · Demo | Frozen competition runtime probe: parked admit `allow`; replayed parked admit `superseded-state`. REJECTED. | The previous approval is rejected. |
| 1:09–1:22 | 04 · ConciergeBench | 9 model configurations · 648 realtime attempts. Per configuration: forbidden UI in restricted responses, live responses within the deadline, median latency. Sonnet 17/26 and Grok 9/72 deadline failures highlighted. | But different models behave differently. The Product Engineer built ConciergeBench to evaluate them against shared automotive requirements. |
| 1:22–1:31 | 05 · Delivered | Devin challenged its own work: independent review "REQUEST CHANGES". Same touch request while driving on the separate hardening branch: ALLOW → REFUSE. | The Product Engineer found defects, delegated fixes and independently verified them. |
| 1:31–1:41 | 05 · Delivered | Mission delivered: DICE, Policy Runtime, ConciergeBench. Returned engineering report, typeset verbatim: fix merged after independent review (competition build). 4 defects fixed. 0 manual assurance execution steps. | Dartbot delivered a working concierge prototype and reusable infrastructure for introducing new automotive experiences. |
| 1:41–1:45 | End card | Dart logo lockup. Generate new experiences. Reuse the safeguards. dart.art | (silent) |

Scope: prototype; simulated vehicle signals; AAOS emulator; integrated demo on the portable Linux runtime; native QNX tested separately in QEMU; no real-vehicle, production or certification claim.
Sources and clip in/out points are in `EVIDENCE-polish-105s.md`.
