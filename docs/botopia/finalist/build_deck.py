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
import shutil
import subprocess
from tempfile import TemporaryDirectory

import pymupdf
from PIL import Image
from pptx import Presentation
from pptx.util import Pt

from editable_layouts import LAYOUTS, Layout


ROOT = Path(__file__).resolve().parent
MEDIA = ROOT / "media"
FRAMES = MEDIA / "frames"
SLIDES = (
    ("01-cover", "0:02"),
    ("02-mission", "0:26"),
    ("03-architecture", "0:36"),
    ("04-cockpit", "0:50.500"),
    ("05-devin-challenge", "1:24"),
    ("06-metrics", "1:16"),
    ("07-close", "1:43"),
    ("08-generation", "0:47"),
    ("09-refusal", "1:05"),
)
DECK = Presentation()
PAGE_WIDTH, PAGE_HEIGHT = 960, 540
DECK.slide_width, DECK.slide_height = Pt(PAGE_WIDTH), Pt(PAGE_HEIGHT)
LOG = (ROOT / "sessions.md").read_text(encoding="utf-8")
CHIEF, BOT, DISCOVERY, QNX, AAOS, *_ = re.findall(r"https://app\.devin\.ai/sessions/\w+", LOG)
REPO = "https://github.com/dart-technologies/"
P20, P113, P44, P120 = (
    REPO + path for path in ("a2ui-qnx/pull/20", "aaos-car-libs/pull/113",
                              "a2ui-qnx/pull/44", "aaos-car-libs/pull/120")
)
NOTES = []
CORE_SLIDES = 7


def word_count(words):
    return len(words.split())


def note(title, slot, words, cue, evidence):
    index = len(NOTES)
    file, stamp = SLIDES[index]
    NOTES.append((title, slot, words, cue, evidence, file, stamp))
    s = DECK.slides.add_slide(DECK.slide_layouts[6])
    with Image.open(FRAMES / f"{file}.png") as frame:
        LAYOUTS[index](Layout(s, frame), MEDIA)
    s.notes_slide.notes_text_frame.text = (
        f"{slot} • {word_count(words)} words • Submitted film frame: {stamp}\n\nNARRATION\n{words}\n\n"
        f"CUE (not spoken)\n{cue}\n\nEVIDENCE / QUALIFIERS (not spoken)\n{evidence}"
    )


note("DICE", "0:00–0:15",
     "AI can generate almost any interface. In a moving vehicle, that’s the problem. We asked our Devin Product Engineer to build a generative car concierge without giving the model authority over policy.",
     "Open on the rebuilt submission cover. Advance at 0:15.",
     f"Cover and brand marks from the final 105-second cut at 777ba9c4 ({P120}); Devin otter plushie photo via Cognition, supplied by Mike.")

note("The mission", "0:15–0:45",
     "Dartbot, our Devin Chief of Staff, took Mike’s mission and delegated it to the AIDV Product Engineer. Here’s the actual handoff. The Product Engineer broke up the work, assigned implementation and testing, and sent the results for independent verification. The submission snapshot counted fifty-six delegated sessions, including sub-delegations. That’s a count of sessions, not of finished tasks.",
     f"At 0:15 show the submission frame, then, if cleared, {CHIEF} and {BOT}. Show creation and handoff only; return by 0:45. If tabs are unavailable, stay on the frame or play the optional six-second silent clip.",
     "The final film uses two authentic Devin excerpts: the forwarded creation request and a separate setup acknowledgment, which confirms receipt, not delivery. Dec 11, 17:31:35 UTC: Mike’s execution order; 17:32:09: Dartbot creates Product Engineer; 17:32:58: Dartbot forwards the mission. "
     "Dec 14 16:10 UTC submission snapshot: 49 direct + 7 sub-delegated descendants = 56; 4 exited early and 6 were still running. The later Dec 15 API listing of 50 direct children includes this deck session and is a different measurement.")

note("Probabilistic UI. Deterministic policy.", "0:45–0:58",
     "The model composes an interface from approved components. The independent policy runtime takes trusted vehicle state and decides what the native Android Automotive host can show.",
     "Point to the state path entering policy, not the model. Advance at 0:58.",
     "Integrated demo: portable Linux policy runtime. Validation: JVM, Linux, AAOS emulator, native QNX binaries in QEMU only. No vehicle validation or certification. "
     "The assurance workflow had zero manual execution steps; direction, setup, and approvals remained human. The release gate re-checks recorded committed evidence; passing it is not a fresh execution of the tests.")

note("The cockpit", "0:58–1:30",
     "Picture a charging stop. In this recorded emulator chapter, while parked, you can see charging options and play video. When we simulate driving, playback stops and the charger summary stays. In a separate runtime probe, replaying the old parked approval is rejected because the vehicle state has changed. Those are policy decisions, not model decisions.",
     "At 0:58 start the silent cockpit-and-refusal.mp4 under narration. Follow parked → driving → refusal in the clip. If playback fails, keep the parked submission frame and narrate the other beats; pre-open driving.png and the slide 9 refusal frame locally for a visual fallback. Advance at 1:30.",
     "Parked frame from 0:50.5 in the final cut. Cached host-owned AAOS chapter, not live generation; live Muse generation (case 03-4) is a separate recorded result at 0:43–0:49. Vehicle motion was simulated. Integrated demo used the portable Linux policy runtime; native QNX was tested separately in QEMU. "
     "The stale-approval refusal (superseded-state) is a separate frozen portable Linux probe. Big Buck Bunny © Blender Foundation, CC BY 3.0 (https://creativecommons.org/licenses/by/3.0/).")

note("Devin challenged its own work", "1:30–2:10",
     "Assurance found defects even after the demo worked. First, QNX ignored the supplied tag in unbound mode. Devin made a mismatched tag fail admission, and a separate agent verified it. Second, Android accepted malformed children or coerced them into identifiers. Devin made those shapes fail closed; assurance verified that too. The sealed challenge separately found the null-byte parsing defect. Three fixes went into the competition build. The hidden-button fix was separate hardening.",
     f"1:30–1:50: indicate the first row, then show {QNX}. 1:50–2:10: indicate the second row and show {AAOS}. If tabs are unavailable, narrate from the four-defect overview. Keep the fourth row separate from the candidate.",
     f"Discovery: {DISCOVERY}, Dec 12 17:53:53 UTC. QNX: diagnosis 17:55:31 → independent review 18:05:36 → merge 18:07:11 ({P20}); PR originally noted native verification pending; later independent assurance records QNX in QEMU. "
     f"AAOS: dispatched 17:54:20 → PR at 18:07:13 → independent verification 18:11:15 → merge 18:15:34 ({P113}). "
     "QNX #25 (raw NUL parser) was the other competition fix, identified by the sealed challenge; the other two came from frozen assurance suites. Each competition fix was verified by an agent other than its author. Separate hardening fix was QNX #40 (not #37); human-reported QNX #39 and grader/process changes were excluded. The hidden-button finding was daemon-side and did not verify renderer touch handling or execute a physical action.")

note("ConciergeBench", "2:10–2:25",
     "ConciergeBench ran nine configurations through six hundred forty-eight attempts on shared development cases. The clock included transport and serving. These are proposals, not unsafe screens. This isn't a universal ranking.",
     "Point to the headline, not individual rows. Advance at 2:25.",
     f"Archive: {P44} at 7b1a2d8 (private). Nine configurations × 72 attempts across seven vendors: Meta, Google, Cognition, Anthropic, xAI, NVIDIA, OpenAI. Mixed grading: Haiku, Grok and Nemotron v2.3; other lanes v2.2. "
     "Ten-second gateway deadline includes serving, transport and CLI startup where applicable; separate 25-second SWE-2.1 Max lane, replicates and injected timeout control excluded. The final matrix shows conditional average over successful responses to one decimal, not pooled passed checks; timeouts lower completion counts but do not get scores. Terra and Grok tie at 99.2, ordered on 72 versus 63 live responses. Sonnet Low: nine hard gates, separately 17/26 restricted responses with forbidden UI proposals. Grok Low: nine of 72 deadline failures, all parked; 5.45-second median for live responses, not timeouts. Nemotron: four live responses, insufficient for quality/latency conclusions. "
     "Hard gates (e.g. length cap or unsupported action claims), transport/deadline failures and proposal emissions are distinct. Not a certification. Separate earlier Muse-only AAOS comparison used five prompt configurations of one model.")

note("Reuse the safeguards", "2:25–3:00",
     "Today the evidence is from emulators, not vehicles. We’d start with parked onboarding and feature discovery. Then we’d seek one design partner, one program, and a controlled pilot. We’d measure task completion, integration time, and policy regressions.\n\nThe Bot delivered a concierge prototype, reusable policy, and automated assurance. AI proposes. The vehicle decides. Devin continuously improves the engineering behind both.",
     "Keep the close card visible through the proposed pilot. By 2:45 begin the close, and stop by 3:00. Advance only for Q&A.",
     "The closing cabin and bezel are editorial, not physical vehicle footage; the displayed cockpit is a parked baseline AAOS emulator capture. All customer and product steps are proposed; no OEM commitment, DICE deployment, real-vehicle validation, ASIL determination, or certification. Before road use: target vehicle signals, distraction and integration validation, OEM cybersecurity, functional safety and homologation. "
     "Pilot: agree thresholds up front; compare task completion, deadline response, integration time and blocking-policy regressions against the fixed-screen baseline. Expansion depends on evidence. "
     "[VERIFY] Mike: only add Dart production distribution after obtaining an approved public source. [VERIFY] No consumption figures or comparable human effort baseline published. Compare implementation, review, setup, reruns and tooling at the same scope/quality; sum person-hours rather than multiplying by parallel calendar time.")

note("Same intent, different vehicle state", "Q&A",
     "This is the separate live-generation recording. The same charger question goes through the gateway, policy runtime, and native host. You see a richer parked response and a brief moving summary. The motion is simulated; this isn’t the cached video-playback chapter or evidence from a real vehicle.",
     "Show for questions about live model generation versus the recorded cockpit sequence.",
     "ConciergeBench case 03-4, baseline-column native AAOS emulator captures from aaos-car-libs PR #123. This frame is the simulated moving result; the preceding parked result appears at 0:43–0:46. Earlier live Muse comparison, separate from the nine-configuration benchmark. Neither result had a recorded mismatch for this case; not a general guarantee.")

note("Old approval, new vehicle state", "Q&A",
     "The frozen runtime allowed an approval while parked. Once the simulated state changed to driving, that old approval was rejected. It’s an actual portable Linux probe, separate from the cockpit recording. The native QNX runtime was verified separately in QEMU, not in a vehicle.",
     "Show for replay questions or as the cockpit fallback. Do not run the probe live.",
     "Frozen probe recorded allow → superseded-state. This is one tested decision with simulated signals, not real-vehicle validation or safety certification.")


def write_script():
    rows = ["# DICE — speaker script", "",
            "Spoken text only counts toward timing; cues and evidence are not spoken.",
            "Estimates use 130 words/minute. Stopwatch rehearsal is still required.", "",
            "The film-frame links are visual references, not the slides. The editable deck omits the film's narration subtitles.", "",
            "| Slide | Film frame | Stage slot | Words | Estimated speaking time |",
            "| --- | --- | --- | ---: | ---: |"]
    for i, (title, slot, words, _, _, file, stamp) in enumerate(NOTES[:CORE_SLIDES], 1):
        n = word_count(words)
        rows.append(f"| {i}. {title} | [{stamp}](media/frames/{file}.png) | {slot} | {n} | {n*60/130:.1f}s |")
    total = sum(word_count(entry[2]) for entry in NOTES[:CORE_SLIDES])
    rows.extend([f"| **Total** | | **3:00 ceiling** | **{total}** | **{total*60/130:.1f}s** |", ""])
    for i, (title, slot, words, cue, evidence, file, stamp) in enumerate(NOTES, 1):
        rows.extend([f"## {i}. {title}", "", f"[Film frame {stamp}](media/frames/{file}.png) · {slot} · {word_count(words)} words · "
                     f"{word_count(words)*60/130:.1f}s estimated", "", words, "",
                     f"**Cue (not spoken):** {cue}", "",
                     f"**Evidence / qualifiers (not spoken):** {evidence}", ""])
    (ROOT / "SPEAKER-NOTES.md").write_text("\n".join(rows), encoding="utf-8")


def write_pdf(deck_path):
    with TemporaryDirectory(prefix="botopia-lo-") as work_dir:
        work = Path(work_dir)
        subprocess.run(
            ["libreoffice", f"-env:UserInstallation={(work / 'profile').as_uri()}", "--headless",
             "--convert-to", "pdf:impress_pdf_Export", "--outdir", str(work), str(deck_path)],
            check=True,
        )
        pdf_path = deck_path.with_suffix(".pdf")
        shutil.move(work / pdf_path.name, pdf_path)


def write_comparison(pdf_path):
    width, height = 720, 405
    sheet = Image.new("RGB", (width * 2, height * len(SLIDES)))
    with pymupdf.open(pdf_path) as pdf:
        if len(pdf) != len(SLIDES):
            raise ValueError(f"Expected {len(SLIDES)} rendered slides, got {len(pdf)}")
        for i, ((file, _), page) in enumerate(zip(SLIDES, pdf)):
            with Image.open(FRAMES / f"{file}.png") as frame:
                sheet.paste(frame.resize((width, height), Image.Resampling.LANCZOS), (0, i * height))
            pixmap = page.get_pixmap(matrix=pymupdf.Matrix(width / page.rect.width, height / page.rect.height))
            rendered = Image.frombytes("RGB", (pixmap.width, pixmap.height), pixmap.samples)
            sheet.paste(rendered.resize((width, height), Image.Resampling.LANCZOS), (width, i * height))
    sheet.save(MEDIA / "editable-comparison.png")


if __name__ == "__main__":
    deck_path = ROOT / "DICE-BOTOPIA-finalist.pptx"
    DECK.save(deck_path)
    write_pdf(deck_path)
    write_comparison(deck_path.with_suffix(".pdf"))
    write_script()
