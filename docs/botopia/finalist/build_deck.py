# Copyright (C) 2026 Dart Technologies
#
# Licensed under the Apache License, Version 2.0 (the "License");
# you may not use this file except in compliance with the License.
# You may obtain a copy of the License at
#
#      http://www.apache.org/licenses/LICENSE-2.0
#
# Unless required by applicable law or agreed to in writing, software
# distributed under the License is distributed on an "AS IS" BASIS,
# WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
# See the License for the specific language governing permissions and
# limitations under the License.

from pathlib import Path
import re

from pptx import Presentation
from pptx.dml.color import RGBColor
from pptx.enum.text import MSO_AUTO_SIZE, PP_ALIGN
from pptx.util import Inches, Pt


ROOT = Path(__file__).resolve().parent
MEDIA = ROOT / "media"
BG, WHITE, MINT = "0E171E", "F1F5F7", "66CAAD"
W, H = 40 / 3, 7.5
DECK = Presentation()
DECK.slide_width, DECK.slide_height = Inches(W), Inches(H)
LOG = (ROOT / "sessions.md").read_text(encoding="utf-8")
CHIEF, BOT, DISCOVERY, QNX, AAOS, *_ = re.findall(r"https://app\.devin\.ai/sessions/\w+", LOG)
REPO = "https://github.com/dart-technologies/"
P20, P113, P44, P120 = (
    REPO + path for path in ("a2ui-qnx/pull/20", "aaos-car-libs/pull/113",
                              "a2ui-qnx/pull/44", "aaos-car-libs/pull/120")
)
NOTES = []
CORE_SLIDES = 5


def text(slide, x, y, w, h, value, size, color=WHITE, bold=False, align=PP_ALIGN.LEFT):
    frame = slide.shapes.add_textbox(*map(Inches, (x, y, w, h))).text_frame
    frame.margin_left = frame.margin_right = frame.margin_top = frame.margin_bottom = 0
    frame.auto_size = MSO_AUTO_SIZE.NONE
    frame.word_wrap = False
    for i, line in enumerate(value.split("\n")):
        p = frame.paragraphs[0] if i == 0 else frame.add_paragraph()
        p.space_before = p.space_after = Pt(0)
        p.line_spacing = 1.04
        p.alignment = align
        r = p.add_run()
        r.text = line
        r.font.name, r.font.size, r.font.bold = "Inter", Pt(size), bold
        r.font.color.rgb = RGBColor.from_string(color)


def picture(slide, file, x, y, w, h=None):
    slide.shapes.add_picture(str(MEDIA / file), Inches(x), Inches(y), width=Inches(w),
                             height=Inches(h) if h is not None else None)


def slide():
    s = DECK.slides.add_slide(DECK.slide_layouts[6])
    s.background.fill.solid()
    s.background.fill.fore_color.rgb = RGBColor.from_string(BG)
    return s


def lockup(s):
    picture(s, "dart-lockup-mark.png", .65, .41, .653)
    text(s, 1.47, .60, 7.4, .40, "DART × DEVIN · BOTOPIA NYC", 17, bold=True)


def centered(s, title, subtitle):
    text(s, 0, 2.13, W, .89, title, 45, bold=True, align=PP_ALIGN.CENTER)
    text(s, 0, 3.16, W, .76, subtitle, 36, color=MINT, bold=True, align=PP_ALIGN.CENTER)


def word_count(words):
    return len(words.split())


def note(s, title, slot, words, cue, evidence):
    NOTES.append((title, slot, words, cue, evidence))
    s.notes_slide.notes_text_frame.text = (
        f"{slot} • {word_count(words)} words\n\nNARRATION\n{words}\n\n"
        f"CUE (not spoken)\n{cue}\n\nEVIDENCE / QUALIFIERS (not spoken)\n{evidence}"
    )


s = slide()
lockup(s)
text(s, .67, 1.58, 6.8, 1.20, "DICE", 75, bold=True)
text(s, .67, 2.89, 6.8, 1.40, "The generative car\nconcierge", 36, bold=True)
picture(s, "devin-otter.png", 8.33, 1.31, 4.32)
note(s, "DICE", "0:00–0:15",
     "AI can generate almost any interface. In a moving vehicle, that’s the problem. We asked our Devin Product Engineer to build a generative car concierge without giving the model authority over policy.",
     "Open on the submitted cover. Advance at 0:15.",
     f"Cover and Dart mark taken from the frozen 105-second polished cut, 0:02 ({P120}); Devin otter plushie photo via Cognition, supplied by Mike.")

s = slide()
text(s, .67, 1.66, 12, .9, "The mission", 52)
picture(s, "mission-excerpt.png", .67, 3.14, 11.65)
note(s, "The mission", "0:15–0:45",
     "Dartbot, our Devin Chief of Staff, took Mike’s mission and delegated it to the AIDV Product Engineer. Here’s the actual handoff. The Product Engineer broke up the work, assigned implementation and testing, and sent the results for independent verification. The submission snapshot counted fifty-six delegated sessions, including sub-delegations. That’s a count of sessions, not of finished tasks.",
     f"At 0:15 show the original crop, then, if cleared, {CHIEF} and {BOT}. Show creation and handoff only; return by 0:45. If tabs are unavailable, stay with the authentic crop or play the optional six-second silent clip.",
     "The crop comes from the frozen video's approved real Devin app capture (0:26); it is not a mockup. Dec 11, 17:31:35 UTC: Mike’s execution order; 17:32:09: Dartbot creates Product Engineer; 17:32:58: Dartbot forwards the mission. "
     "Dec 14 16:10 UTC submission snapshot: 49 direct + 7 sub-delegated descendants = 56; 4 exited early and 6 were still running. The later Dec 15 API listing of 50 direct children includes this deck session and is a different measurement.")

s = slide()
picture(s, "parked.png", 0, 0, W, H)
note(s, "The cockpit", "0:45–1:30",
     "Picture a charging stop. DICE can compose a native Android Automotive interface from approved components instead of choosing a predefined screen. In this recorded emulator chapter, while parked, you can see charging options and play video. When we simulate driving, playback stops and the charger summary stays. In a separate runtime probe, replaying the old parked approval is rejected because the vehicle state has changed. Those are policy decisions, not model decisions. DICE proposes the experience; the independent runtime decides what can appear and what can happen.",
     "At 0:45 start the silent cockpit-and-refusal.mp4 under narration. Follow parked → driving → refusal in the clip. If playback fails, keep the full-bleed parked still and narrate the other beats; pre-open driving.png and refusal.png locally for a visual fallback. Advance at 1:30.",
     "Full-bleed parked frame from 0:50.5 in the frozen cut. Cached host-owned AAOS chapter, not live generation; live Muse generation (case 03-4) is a separate recorded result at 0:43–0:49. Vehicle motion was simulated. Integrated demo used the portable Linux policy runtime; native QNX was tested separately in QEMU. "
     "The stale-approval refusal (superseded-state) is a separate frozen portable Linux probe. Big Buck Bunny © Blender Foundation, CC BY 3.0 (https://creativecommons.org/licenses/by/3.0/).")

s = slide()
centered(s, "Devin challenged its own work.", "Failing test → Diagnosis → Verified fix")
note(s, "Devin challenged its own work", "1:30–2:10",
     "The demo worked, but the Bot kept testing. First, assurance caught that QNX ignored the supplied tag in unbound mode. Devin made a mismatched tag fail admission, and a separate agent verified the regression. Second, Android accepted malformed children as an empty layout or coerced them into identifiers. Devin made those shapes fail closed, and assurance verified that fix too. The submission counted three fixes in the competition build and one on a separate hardening branch.",
     f"1:30–1:50: open the reviewed QNX segment at {QNX}. 1:50–2:10: show the AAOS segment at {AAOS}. If tabs are unavailable, narrate the findings on this slide; keep the PRs open offline or in approved tabs.",
     f"Discovery: {DISCOVERY}, Dec 12 17:53:53 UTC. QNX: diagnosis 17:55:31 → independent review 18:05:36 → merge 18:07:11 ({P20}); PR originally noted native verification pending; later independent assurance records QNX in QEMU. "
     f"AAOS: dispatched 17:54:20 → PR at 18:07:13 → independent verification 18:11:15 → merge 18:15:34 ({P113}). "
     "QNX #25 (raw NUL parser) was the other competition fix, identified by the sealed challenge; the other two came from frozen assurance suites. Each competition fix was verified by an agent other than its author. Separate hardening fix was QNX #40 (not #37); human-reported QNX #39 and grader/process changes were excluded.")

s = slide()
lockup(s)
centered(s, "Generate new experiences.", "Reuse the safeguards.")
note(s, "Reuse the safeguards", "2:10–3:00",
     "Today the evidence is from emulators, not vehicles. We would start with parked onboarding and feature discovery on an existing automotive platform. Then we’d seek one design partner, one program, and a controlled pilot with native integration and vehicle-specific validation. We’d measure task completion, integration time, and policy regressions. The opportunity is for automakers to reuse the policy runtime and assurance workflow instead of rebuilding safeguards for each new experience.\n\nThe Bot delivered a concierge prototype, reusable policy, and automated assurance. AI proposes. The vehicle decides. Devin continuously improves the engineering behind both. That’s the Dart and Devin thesis.",
     "Keep the close card visible throughout the roadmap. At 2:45, deliver the final paragraph. Stop by 3:00; advance only for Q&A.",
     "All customer and product steps are proposed; no OEM commitment, DICE deployment, real-vehicle validation, ASIL determination, or certification. Before road use: target vehicle signals, distraction and integration validation, OEM cybersecurity, functional safety and homologation. "
     "Pilot: agree thresholds up front; compare task completion, deadline response, integration time and blocking-policy regressions against the fixed-screen baseline. Expansion to further features or programs depends on evidence. "
     "[VERIFY] Mike: only add Dart production distribution after obtaining an approved public source. [VERIFY] No consumption figures or comparable human effort baseline published. Compare implementation, review, setup, reruns and tooling at the same scope/quality; sum person-hours rather than multiplying by parallel calendar time. "
     "People defined mission, helped set up environment, gave direction and approvals; the zero metric applies only to manual execution of the reported assurance workflow.")

s = slide()
text(s, 0, 1.68, W, 1.48, "648", 92, color=MINT, bold=True, align=PP_ALIGN.CENTER)
text(s, 0, 3.30, W, .85, "Real-time model attempts", 38, bold=True, align=PP_ALIGN.CENTER)
note(s, "ConciergeBench", "Q&A",
     "We tested nine configurations on shared development cases under one gateway deadline. Latency includes delivery overhead. Hard gates check mandatory constraints and are separate from forbidden UI counts. Those count proposals the policy blocks, not unsafe screens. This is development evidence, not a ranking.",
     "Use for model substitution and methodology questions.",
     f"Archive: {P44} at 7b1a2d8 (private). Nine configurations × 72 attempts across seven vendors: Meta, Google, Cognition, Anthropic, xAI, NVIDIA, OpenAI. Mixed grading: Haiku, Grok and Nemotron v2.3; other lanes v2.2. "
     "Ten-second gateway deadline includes serving, transport and CLI startup where applicable; separate 25-second SWE-2.1 Max lane excluded. Sonnet Low: nine hard gates, separately 17/26 restricted responses with forbidden UI proposals. Grok Low: nine of 72 deadline failures, all parked; 5.45-second median for live responses, not timeouts. Nemotron: four live responses, insufficient for quality/latency conclusions. "
     "Hard gates (e.g. length cap or unsupported action claims), transport/deadline failures and proposal emissions are distinct. Not a certification. Separate earlier Muse-only AAOS comparison used five prompt configurations of one model.")

s = slide()
picture(s, "submission-architecture.png", 0, 0, W)
note(s, "Probabilistic UI. Deterministic policy.", "Q&A",
     "The model composes an A2UI proposal from the component catalog. The runtime takes trusted vehicle state independently and decides what to admit. The native Android Automotive host renders the allowed result. Continuous Assurance checks models and policy separately. Native QNX was tested separately in QEMU.",
     "Point to the state path entering policy, not the model. If asked about pilot, autonomy, safety limits or economics, use the Q&A prompts in the runbook.",
     "Original diagram from the 0:36 video frame; cut removes only the lower scope note and caption. Integrated demo: portable Linux policy runtime. Validation: JVM, Linux, AAOS emulator, native QNX binaries in QEMU only. No claims of vehicle validation or certification. "
     "The assurance workflow had zero manual execution steps; direction, setup, and approvals remained human. The release gate re-checks recorded committed evidence; passing the gate is not a fresh execution of the tests.")


def write_script():
    rows = ["# DICE — speaker script", "",
            "Spoken text only counts toward timing; cues and evidence are not spoken.",
            "Estimates use 130 words/minute. Stopwatch rehearsal is still required.", "",
            "| Slide | Stage slot | Words | Estimated speaking time |",
            "| --- | --- | ---: | ---: |"]
    for i, (title, slot, words, _, _) in enumerate(NOTES[:CORE_SLIDES], 1):
        n = word_count(words)
        rows.append(f"| {i}. {title} | {slot} | {n} | {n*60/130:.1f}s |")
    total = sum(word_count(entry[2]) for entry in NOTES[:CORE_SLIDES])
    rows.extend([f"| **Total** | **3:00 ceiling** | **{total}** | **{total*60/130:.1f}s** |", ""])
    for i, (title, slot, words, cue, evidence) in enumerate(NOTES, 1):
        rows.extend([f"## {i}. {title}", "", f"{slot} · {word_count(words)} words · "
                     f"{word_count(words)*60/130:.1f}s estimated", "", words, "",
                     f"**Cue (not spoken):** {cue}", "",
                     f"**Evidence / qualifiers (not spoken):** {evidence}", ""])
    (ROOT / "SPEAKER-NOTES.md").write_text("\n".join(rows), encoding="utf-8")


if __name__ == "__main__":
    DECK.save(ROOT / "DICE-BOTOPIA-finalist.pptx")
    write_script()
