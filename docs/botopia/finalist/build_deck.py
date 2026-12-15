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

from collections.abc import Callable
from dataclasses import dataclass
from functools import partial
from pathlib import Path
import re
import shutil
import subprocess
from tempfile import TemporaryDirectory

import pymupdf
from PIL import Image
from pptx import Presentation
from pptx.util import Pt

import editable_layouts as layouts


ROOT = Path(__file__).resolve().parent
MEDIA = ROOT / "media"
FRAMES = MEDIA / "frames"


@dataclass(frozen=True)
class Scene:
    file: str
    chapter: str
    title: str
    start: str
    frame: str
    render: Callable
    evidence: str = ""


PROBLEM = "01 · Problem"
SOLUTION = "02 · Solution"
DEMO = "03 · Demo"
OUTCOMES = "05 · Outcomes"
PROBLEM_EVIDENCE = "Fixed menu tiles are conceptual. The parked screen is the native AAOS emulator baseline for case 03-4, with simulated vehicle state."
GENERATION_EVIDENCE = "Earlier Muse baseline comparison (case 03-4), separate from the cached cockpit and nine-configuration benchmark; not a general safety guarantee."
SCENES = (
    Scene("01-cover", "Cover", "DICE", "0:00", "0:02", layouts.cover),
    Scene("problem-menus", PROBLEM, "From fixed menus to a generative concierge", "0:04", "0:07",
          partial(layouts.problem, title="From fixed menus to a generative concierge"), PROBLEM_EVIDENCE),
    Scene("problem-permissions", PROBLEM, "What can the driver see and do?", "0:09.800", "0:13",
          partial(layouts.problem, title="What can the driver see and do?"), PROBLEM_EVIDENCE),
    Scene("problem-safeguards", PROBLEM, "Reuse safeguards across experiences", "0:16.900", "0:20",
          partial(layouts.problem, title="Reuse safeguards across experiences"), PROBLEM_EVIDENCE),
    Scene("02-mission", SOLUTION, "Mission handoff", "0:23", "0:26", layouts.mission),
    Scene("03-architecture", SOLUTION, "Architecture", "0:29", "0:36", layouts.architecture),
    Scene("generation-parked", DEMO, "Native generation · parked", "0:43", "0:44.500",
          partial(layouts.generation, state="Parked"), GENERATION_EVIDENCE),
    Scene("08-generation", DEMO, "Native generation · moving", "0:46", "0:47",
          partial(layouts.generation, state="Moving")),
    Scene("04-cockpit", DEMO, "Cached cockpit · parked", "0:49", "0:50.500",
          partial(layouts.cockpit, state="Parked")),
    Scene("cockpit-moving", DEMO, "Cached cockpit · driving", "0:55.067", "0:59",
          partial(layouts.cockpit, state="Driving"),
          "Continuous cached AAOS emulator take, not live generation. The simulated drive signal precedes the settled compact view."),
    Scene("09-refusal", DEMO, "Previous approval rejected", "1:02", "1:05", layouts.refusal),
    Scene("06-metrics", "04 · ConciergeBench", "Benchmark matrix", "1:09", "1:16", layouts.benchmark),
    Scene("05-devin-challenge", OUTCOMES, "Four defects and their impact", "1:22", "1:24", layouts.defects),
    Scene("hardening", OUTCOMES, "Hidden doesn't mean disabled", "1:26.400", "1:28", layouts.hardening,
          "Separate hardening PR #40, outside the frozen competition build. Review found the daemon permission still granted even after the button was hidden. The baseline probe still contained the button; the fixed probe refused permission. No physical action or renderer touch handling was verified."),
    Scene("outcome-summary", OUTCOMES, "A working concierge. Reusable safeguards.", "1:31", "1:36", layouts.outcome,
          "56 sessions = 49 direct + 7 sub-delegated in the Dec 14 16:10 UTC snapshot, including early exits and in-progress sessions. 4 defects = 3 competition fixes + 1 separate hardening fix. Zero manual steps applies only to assurance execution; humans directed, set up and approved work. The chart is 553 live responses in 648 attempts, not 553 successful or safe UI outcomes. The QNX test was separate in QEMU."),
    Scene("07-close", "Close", "Probabilistic UI. Deterministic Policy.", "1:41", "1:43", layouts.close),
)
BY_FILE = {scene.file: scene for scene in SCENES}
SLIDE_NUMBER = {scene.file: i for i, scene in enumerate(SCENES, 1)}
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
PRESENTER_NOTES = {}
STAGE_ORDER = (
    "01-cover", "problem-menus", "02-mission", "03-architecture", "04-cockpit",
    "06-metrics", "05-devin-challenge", "outcome-summary", "07-close",
)


def word_count(words):
    return len(words.split())


def note(file, title, slot, words, cue, evidence):
    PRESENTER_NOTES[file] = (title, slot, words, cue, evidence)


note("01-cover", "DICE", "0:00–0:06",
     "AI can generate almost any interface. In a moving vehicle, that’s the problem.",
     "Open on the cover, then show the Problem comparison at 0:06.",
     f"Cover and brand marks from the final 105-second cut at 777ba9c4 ({P120}); Devin otter plushie photo via Cognition, supplied by Mike.")

note("problem-menus", "Set the context", "0:06–0:15",
     "We asked our Devin Product Engineer to build a generative car concierge without giving the model authority over policy.",
     "Use the fixed-menu comparison, then advance directly to the mission at 0:15.",
     PROBLEM_EVIDENCE)

note("02-mission", "The mission", "0:15–0:45",
     "Dartbot, our Devin Chief of Staff, took Mike’s mission and delegated it to the AIDV Product Engineer. Here’s the actual handoff. The Product Engineer broke up the work, assigned implementation and testing, and sent the results for independent verification. The submission snapshot counted fifty-six delegated sessions, including sub-delegations. That’s a count of sessions, not of finished tasks.",
     f"At 0:15 show the submission frame, then, if cleared, {CHIEF} and {BOT}. Show creation and handoff only; return by 0:45. If tabs are unavailable, stay on the frame or play the optional six-second silent clip.",
     "The final film uses two authentic Devin excerpts: the forwarded creation request and a separate setup acknowledgment, which confirms receipt, not delivery. Dec 11, 17:31:35 UTC: Mike’s execution order; 17:32:09: Dartbot creates Product Engineer; 17:32:58: Dartbot forwards the mission. "
     "Dec 14 16:10 UTC submission snapshot: 49 direct + 7 sub-delegated descendants = 56; 4 exited early and 6 were still running. The later Dec 15 API listing of 50 direct children includes this deck session and is a different measurement.")

note("03-architecture", "Probabilistic UI. Deterministic policy.", "0:45–0:58",
     "The model composes an interface from approved components. The independent policy runtime takes trusted vehicle state and decides what the native Android Automotive host can show.",
     "Point to the state path entering policy, not the model. Advance at 0:58.",
     "Integrated demo: portable Linux policy runtime. Validation: JVM, Linux, AAOS emulator, native QNX binaries in QEMU only. No vehicle validation or certification. "
     "The assurance workflow had zero manual execution steps; direction, setup, and approvals remained human. The release gate re-checks recorded committed evidence; passing it is not a fresh execution of the tests.")

note("04-cockpit", "The cockpit", "0:58–1:30",
     "Picture a charging stop. In this recorded emulator chapter, while parked, you can see charging options and play video. When we simulate driving, playback stops and the charger summary stays. In a separate runtime probe, replaying the old parked approval is rejected because the vehicle state has changed. Those are policy decisions, not model decisions.",
     "At 0:58 start the silent cockpit-and-refusal.mp4 under narration. Follow parked → driving → refusal in the clip. If playback fails, keep the parked slide and narrate the other beats; pre-open the driving and refusal reference images locally for a visual fallback. Advance at 1:30.",
     "Parked frame from 0:50.5 in the final cut. Cached host-owned AAOS chapter, not live generation; live Muse generation (case 03-4) is a separate recorded result at 0:43–0:49. Vehicle motion was simulated. Integrated demo used the portable Linux policy runtime; native QNX was tested separately in QEMU. "
     "The stale-approval refusal (superseded-state) is a separate frozen portable Linux probe. Big Buck Bunny © Blender Foundation, CC BY 3.0 (https://creativecommons.org/licenses/by/3.0/).")

note("05-devin-challenge", "Devin challenged its own work", "1:45–2:25",
     "Assurance found defects even after the demo worked. First, QNX ignored the supplied tag in unbound mode. Devin made a mismatched tag fail admission, and a separate agent verified it. Second, Android accepted malformed children or coerced them into identifiers. Devin made those shapes fail closed; assurance verified that too. The sealed challenge separately found the null-byte parsing defect. Three fixes went into the competition build. The hidden-button fix was separate hardening.",
     f"1:45–2:05: indicate the first row, then show {QNX}. 2:05–2:25: indicate the second row and show {AAOS}. If tabs are unavailable, narrate from the four-defect overview. Keep the fourth row separate from the candidate.",
     f"Discovery: {DISCOVERY}, Dec 12 17:53:53 UTC. QNX: diagnosis 17:55:31 → independent review 18:05:36 → merge 18:07:11 ({P20}); PR originally noted native verification pending; later independent assurance records QNX in QEMU. "
     f"AAOS: dispatched 17:54:20 → PR at 18:07:13 → independent verification 18:11:15 → merge 18:15:34 ({P113}). "
     "QNX #25 (raw NUL parser) was the other competition fix, identified by the sealed challenge; the other two came from frozen assurance suites. Each competition fix was verified by an agent other than its author. Separate hardening fix was QNX #40 (not #37); human-reported QNX #39 and grader/process changes were excluded. The hidden-button finding was daemon-side and did not verify renderer touch handling or execute a physical action.")

note("06-metrics", "ConciergeBench", "1:30–1:45",
     "ConciergeBench ran nine configurations through six hundred forty-eight attempts on shared development cases. The clock included transport and serving. These are proposals, not unsafe screens. This isn't a universal ranking.",
     "Point to the headline, not individual rows. Advance at 1:45.",
     f"Archive: {P44} at 7b1a2d8 (private). Nine configurations × 72 attempts across seven vendors: Meta, Google, Cognition, Anthropic, xAI, NVIDIA, OpenAI. Mixed grading: Haiku, Grok and Nemotron v2.3; other lanes v2.2. "
     "Ten-second gateway deadline includes serving, transport and CLI startup where applicable; separate 25-second SWE-2.1 Max lane, replicates and injected timeout control excluded. The final matrix shows conditional average over successful responses to one decimal, not pooled passed checks; timeouts lower completion counts but do not get scores. Terra and Grok tie at 99.2, ordered on 72 versus 63 live responses. Sonnet Low: nine hard gates, separately 17/26 restricted responses with forbidden UI proposals. Grok Low: nine of 72 deadline failures, all parked; 5.45-second median for live responses, not timeouts. Nemotron: four live responses, insufficient for quality/latency conclusions. "
     "Hard gates (e.g. length cap or unsupported action claims), transport/deadline failures and proposal emissions are distinct. Not a certification. Separate earlier Muse-only AAOS comparison used five prompt configurations of one model.")

note("outcome-summary", "Reuse the safeguards", "2:25–2:52",
     "Today the evidence is from emulators, not vehicles. We’d start with parked onboarding and feature discovery. Then we’d seek one design partner, one program, and a controlled pilot. We’d measure task completion, integration time, and policy regressions.\n\nThe Bot delivered a concierge prototype, reusable policy, and automated assurance.",
     "Show the outcome summary through the proposed pilot, then advance to the close at 2:52.",
     "All customer and product steps are proposed; no OEM commitment, DICE deployment, real-vehicle validation, ASIL determination, or certification. Before road use: target vehicle signals, distraction and integration validation, OEM cybersecurity, functional safety and homologation. "
     "Pilot: agree thresholds up front; compare task completion, deadline response, integration time and blocking-policy regressions against the fixed-screen baseline. Expansion depends on evidence. "
     "[VERIFY] Mike: only add Dart production distribution after obtaining an approved public source. [VERIFY] No consumption figures or comparable human effort baseline published. Compare implementation, review, setup, reruns and tooling at the same scope/quality; sum person-hours rather than multiplying by parallel calendar time.")

note("07-close", "Close", "2:52–3:00",
     "AI proposes. The vehicle decides. Devin continuously improves the engineering behind both.",
     "Stay on the close card and stop by 3:00.",
     "The closing cabin and bezel are editorial, not physical vehicle footage; the displayed cockpit is a parked baseline AAOS emulator capture.")

note("08-generation", "Same intent, different vehicle state", "Q&A",
     "This is the separate live-generation recording. The same charger question goes through the gateway, policy runtime, and native host. You see a richer parked response and a brief moving summary. The motion is simulated; this isn’t the cached video-playback chapter or evidence from a real vehicle.",
     "Show for questions about live model generation versus the recorded cockpit sequence.",
     "ConciergeBench case 03-4, baseline-column native AAOS emulator captures from aaos-car-libs PR #123. This frame is the simulated moving result; the preceding parked result appears at 0:43–0:46. Earlier live Muse comparison, separate from the nine-configuration benchmark. Neither result had a recorded mismatch for this case; not a general guarantee.")

note("09-refusal", "Old approval, new vehicle state", "Q&A",
     "The frozen runtime allowed an approval while parked. Once the simulated state changed to driving, that old approval was rejected. It’s an actual portable Linux probe, separate from the cockpit recording. The native QNX runtime was verified separately in QEMU, not in a vehicle.",
     "Show for replay questions or as the cockpit fallback. Do not run the probe live.",
     "Frozen probe recorded allow → superseded-state. This is one tested decision with simulated signals, not real-vehicle validation or safety certification.")


def timestamp_ms(timestamp):
    *units, seconds = timestamp.replace(",", ".").split(":")
    whole, _, fraction = seconds.partition(".")
    total = 0
    for unit in (*units, whole):
        total = total * 60 + int(unit)
    return total * 1000 + int(fraction.ljust(3, "0"))


def film_sections():
    subtitles = (MEDIA / "botopia-finish-105s.en.srt").read_text(encoding="utf-8")
    cues = []
    for block in re.split(r"\n\s*\n", subtitles.strip()):
        _, timing, *lines = block.splitlines()
        start, end = timing.split(" --> ")
        cues.append((timestamp_ms(start), timestamp_ms(end), " ".join(lines)))
    for i, scene in enumerate(SCENES):
        end = SCENES[i + 1].start if i + 1 < len(SCENES) else "1:45"
        lo, hi = timestamp_ms(scene.start), timestamp_ms(end)
        narration = [
            text + (" [cue spans the scene cut]" if start < lo or stop > hi else "")
            for start, stop, text in cues if start < hi and stop > lo
        ]
        yield scene, end, "\n".join(narration) or "(No spoken narration in this scene.)"


def evidence_for(scene):
    presenter = PRESENTER_NOTES.get(scene.file)
    return "\n\n".join(dict.fromkeys(filter(None, [scene.evidence, presenter[4] if presenter else ""])))


def write_slides(sections):
    for scene, end, narration in sections:
        slide = DECK.slides.add_slide(DECK.slide_layouts[6])
        with Image.open(FRAMES / f"{scene.file}.png") as frame:
            scene.render(layouts.Layout(slide, frame), MEDIA)
        evidence = evidence_for(scene)
        slide.notes_slide.notes_text_frame.text = (
            f"{scene.chapter} · {scene.title}\nFilm: {scene.start}–{end} · Reference frame: {scene.frame}\n\n"
            f"FILM NARRATION\n{narration}"
            + (f"\n\nEVIDENCE / QUALIFIERS (not spoken)\n{evidence}" if evidence else "")
        )


def write_script(sections):
    rows = ["# DICE — speaker notes", "",
            "The deck follows the film in chronological order. Film narration is in the PPTX notes, not on the slides. "
            "A cue spanning a cut appears in both adjacent scenes.", "",
            "## Film scene index", "",
            "| Deck slide | Chapter | Scene | Film time | Reference frame |",
            "| ---: | --- | --- | --- | --- |"]
    for i, (scene, end, _) in enumerate(sections, 1):
        rows.append(f"| {i} | {scene.chapter} | {scene.title} | {scene.start}–{end} | "
                    f"[{scene.frame}](media/frames/{scene.file}.png) |")
    rows.extend(["", "## Film narration", ""])
    for i, (scene, end, narration) in enumerate(sections, 1):
        rows.extend([f"### {i}. {scene.title} ({scene.start}–{end})", "", narration.replace("\n", "\n\n"), ""])
    rows.extend(["## Three-minute presenter script", "",
                 "For the timed talk, keep these nine deck slides in this order. Use the remaining scenes for Q&A or editing. "
                 "This script is separate from the film narration in the PPTX. Estimates use 130 words/minute and exclude navigation; "
                 "rehearse with a stopwatch.", "",
                 "| Deck slide | Stage slot | Words | Estimated speaking time |",
                 "| --- | --- | ---: | ---: |"])
    for file in STAGE_ORDER:
        title, slot, words, _, _ = PRESENTER_NOTES[file]
        n = word_count(words)
        rows.append(f"| {SLIDE_NUMBER[file]}. {title} | {slot} | {n} | {n*60/130:.1f}s |")
    total = sum(word_count(PRESENTER_NOTES[file][2]) for file in STAGE_ORDER)
    rows.extend([f"| **Total** | **3:00 ceiling** | **{total}** | **{total*60/130:.1f}s** |", ""])
    for file in (*STAGE_ORDER, "08-generation", "09-refusal"):
        title, slot, words, cue, _ = PRESENTER_NOTES[file]
        rows.extend([f"### {SLIDE_NUMBER[file]}. {title}", "",
                     f"{slot} · {word_count(words)} words · {word_count(words)*60/130:.1f}s estimated", "", words, "",
                     f"**Cue (not spoken):** {cue}", "",
                     f"**Evidence / qualifiers (not spoken):** {evidence_for(BY_FILE[file])}", ""])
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
    sheet = Image.new("RGB", (width * 2, height * len(SCENES)))
    contact = Image.new("RGB", (1920, 270 * ((len(SCENES) + 3) // 4)))
    with pymupdf.open(pdf_path) as pdf:
        if len(pdf) != len(SCENES):
            raise ValueError(f"Expected {len(SCENES)} rendered slides, got {len(pdf)}")
        for i, (scene, page) in enumerate(zip(SCENES, pdf)):
            with Image.open(FRAMES / f"{scene.file}.png") as frame:
                sheet.paste(frame.resize((width, height), Image.Resampling.LANCZOS), (0, i * height))
                contact.paste(frame.resize((480, 270), Image.Resampling.LANCZOS), (i % 4 * 480, i // 4 * 270))
            pixmap = page.get_pixmap(matrix=pymupdf.Matrix(width / page.rect.width, height / page.rect.height))
            rendered = Image.frombytes("RGB", (pixmap.width, pixmap.height), pixmap.samples)
            sheet.paste(rendered.resize((width, height), Image.Resampling.LANCZOS), (width, i * height))
    sheet.save(MEDIA / "editable-comparison.png")
    contact.save(MEDIA / "contact-sheet.png")


if __name__ == "__main__":
    sections = list(film_sections())
    write_slides(sections)
    deck_path = ROOT / "DICE-BOTOPIA-finalist.pptx"
    DECK.save(deck_path)
    write_pdf(deck_path)
    write_comparison(deck_path.with_suffix(".pdf"))
    write_script(sections)
