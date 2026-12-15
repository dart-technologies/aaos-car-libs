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
from pptx.enum.shapes import MSO_SHAPE
from pptx.enum.text import MSO_ANCHOR, MSO_AUTO_SIZE
from pptx.util import Inches, Pt


ROOT = Path(__file__).resolve().parent
MEDIA = ROOT / "media"
BG, INK, MUTED = "101820", "F4F8FA", "A9BCCD"
CARD, LINE, MINT, GOLD = "1D303E", "3A5669", "70DEC4", "FFBD73"
W, H = 13.333333, 7.5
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


def rgb(hex_color):
    return RGBColor.from_string(hex_color)


def box(slide, x, y, w, h, fill=CARD, edge=None):
    sh = slide.shapes.add_shape(MSO_SHAPE.RECTANGLE, *map(Inches, (x, y, w, h)))
    sh.fill.solid()
    sh.fill.fore_color.rgb = rgb(fill)
    if edge:
        sh.line.color.rgb = rgb(edge)
        sh.line.width = Pt(.8)
    else:
        sh.line.fill.background()
    return sh


def txt(slide, x, y, w, h, value, size=20, color=INK, bold=False, url=None):
    sh = slide.shapes.add_textbox(*map(Inches, (x, y, w, h)))
    if url:
        sh.click_action.hyperlink.address = url
    tf = sh.text_frame
    tf.margin_left = tf.margin_right = tf.margin_top = tf.margin_bottom = 0
    tf.vertical_anchor = MSO_ANCHOR.TOP
    tf.auto_size = MSO_AUTO_SIZE.NONE
    tf.word_wrap = True
    for i, line in enumerate(value.split("\n")):
        p = tf.paragraphs[0] if i == 0 else tf.add_paragraph()
        p.space_before = p.space_after = Pt(0)
        p.line_spacing = 1.07
        r = p.add_run()
        r.text = line
        r.font.name, r.font.size, r.font.bold = "Inter", Pt(size), bold
        r.font.color.rgb = rgb(color)
        r.font.underline = bool(url)


def pic(slide, file, x, y, w, h=None):
    slide.shapes.add_picture(str(MEDIA / file), Inches(x), Inches(y), width=Inches(w),
                             height=Inches(h) if h is not None else None)


def page(section, title=None, size=40):
    s = DECK.slides.add_slide(DECK.slide_layouts[6])
    s.background.fill.solid()
    s.background.fill.fore_color.rgb = rgb(BG)
    txt(s, .56, .33, 12.15, .28, "DART × DEVIN  /  BOTOPIA NYC     •     " + section, 12, MUTED, True)
    if title:
        txt(s, .56, .85, 12.2, .82, title, size, INK, True)
    box(s, .56, 7.06, 12.21, .012, LINE)
    txt(s, 12.23, 7.18, .55, .23, f"{len(DECK.slides):02d}", 11, MUTED, True)
    return s


def foot(s, value, url=None):
    txt(s, .56, 7.16, 11.5, .25, value, 10.5, MUTED, url=url)


def panel(s, x, y, w, h, label, body, accent=MINT, size=20, url=None):
    box(s, x, y, w, h)
    box(s, x, y, .035, h, accent)
    txt(s, x+.20, y+.18, w-.4, .3, label, 13, accent, True, url=url)
    txt(s, x+.20, y+.62, w-.4, h-.64, body, size)


def note(s, title, slot, words, cue, evidence=""):
    NOTES.append((title, slot, words, cue, evidence))
    label = f"{slot} • {word_count(words)} words"
    data = f"{label}\n\nNARRATION\n{words}\n\nCUE (not spoken)\n{cue}"
    if evidence:
        data += f"\n\nEVIDENCE / QUALIFIERS (not spoken)\n{evidence}"
    s.notes_slide.notes_text_frame.text = data


def word_count(words):
    return len(words.split())


s = page("01  /  THE MISSION")
box(s, .57, 1.45, .06, 3.18, MINT)
txt(s, .78, 1.43, 4.85, 1.1, "AI proposes.", 46, INK, True)
txt(s, .78, 2.49, 4.85, 1.65, "The vehicle\ndecides.", 44, MINT, True)
txt(s, .81, 5.21, 4.35, 1, "DICE\nThe generative car concierge", 21, MUTED)
pic(s, "parked.png", 5.63, 1.65, 7.13)
txt(s, 5.63, 5.82, 7.13, .34, "NATIVE AAOS  /  PARKED  /  RECORDED EMULATOR", 12, MINT, True)
foot(s, "Cached DICE chapter · Big Buck Bunny © Blender Foundation, CC BY 3.0", "https://creativecommons.org/licenses/by/3.0/")
note(s, "AI proposes. The vehicle decides.", "0:00–0:15",
     "AI can generate almost any interface. In a moving vehicle, that’s the problem. We asked our Devin Product Engineer to build a generative car concierge without giving the model authority over policy.",
     "Start on the cockpit still. Advance at 0:15.",
     "Still from the frozen polished cut at 0:50.5; cached AAOS emulator chapter, not live generation or driving footage from a real vehicle.")

s = page("02  /  DELEGATION", "Meet the Bot")
txt(s, .56, 1.77, 12, .34, "EXCERPT FROM DEVIN SESSION LOG   /   DEC 11, 2026   /   UTC", 13, MINT, True)
for i, (time, title, content) in enumerate([
    ("17:31:35", "MIKE → DARTBOT", "“create AIDV Product Engineer Bot for a16z BOTOPIA”"),
    ("17:32:09", "DARTBOT CREATES THE BOT", "AIDV Product Engineer"),
    ("17:32:58", "DARTBOT DELEGATES", "Dartbot messages the new Bot with the mission."),
]):
    y = 2.27 + i*1.03
    box(s, .56, y, 12.21, .92)
    txt(s, .76, y+.23, 1.45, .45, time, 19, MINT, True)
    txt(s, 2.28, y+.13, 10.15, .24, title, 11, MUTED, True)
    txt(s, 2.28, y+.40, 10.15, .43, content, 15.5)
for i, (title, url) in enumerate([("CHIEF OF STAFF", CHIEF), ("PRODUCT ENGINEER", BOT)]):
    x = .56 + 6.18*i
    txt(s, x, 5.63, 5.9, .28, title, 12, MINT, True)
    txt(s, x, 5.96, 5.95, .34, url, 9.5, MUTED, url=url)
foot(s, "Session record excerpts · not a screenshot")
note(s, "Meet the Bot", "0:15–0:45",
     "Dartbot, our Devin Chief of Staff, took Mike’s mission and delegated it to the AIDV Product Engineer. Here’s the actual handoff. The Product Engineer broke up the work, assigned implementation and testing, and sent the results for independent verification. The submission snapshot counted fifty-six delegated sessions, including sub-delegations. That’s a count of sessions, not of finished tasks.",
     f"Pre-open {CHIEF} and {BOT}. Show mission → Bot creation → handoff → resulting work, then return by 0:45. If tabs are unavailable or unreviewed, stay on the real log timeline; optional silent submitted handoff cut is six seconds. Mike can replace the cards with cleared, cropped live screenshots.",
     "Frozen submission snapshot: Dec 14 16:10 UTC, 49 direct + 7 sub-delegated descendants of AIDV Product Engineer; 4 exited early, 6 were still running. Do not recalculate from the later direct-only listing.")

s = page("03  /  COCKPIT", "DICE: The generative car concierge", 35)
for x, title, file, sub in [
    (.56, "01  PARKED", "parked.png", "Video and charger options"),
    (4.69, "02  DRIVING · SIMULATED", "driving.png", "Playback stops. Charger summary stays."),
]:
    txt(s, x, 2, 3.97, .34, title, 14, MINT, True)
    pic(s, file, x, 2.49, 3.96)
    txt(s, x, 4.89, 3.95, .75, sub, 16, INK)
txt(s, 8.82, 2, 3.96, .34, "03  STALE APPROVAL", 14, GOLD, True)
box(s, 8.82, 2.49, 3.96, 2.2275, CARD, LINE)
pic(s, "refusal.png", 8.99, 2.81, 3.63)
txt(s, 8.82, 4.89, 3.96, .75, "Old parked approval is refused.", 16)
txt(s, .56, 6.16, 12.1, .40, "A2UI composes the interface. Independent vehicle policy decides what’s permitted.", 19, MINT, True)
foot(s, "Recorded cached AAOS chapter + separate frozen Linux probe · Big Buck Bunny © Blender Foundation, CC BY 3.0",
     "https://creativecommons.org/licenses/by/3.0/")
note(s, "DICE: The generative car concierge", "0:45–1:30",
     "Picture a charging stop. DICE can compose a native Android Automotive interface from approved components instead of choosing a predefined screen. In this recorded emulator chapter, while parked, you can see charging options and play video. When we simulate driving, playback stops and the charger summary stays. In a separate runtime probe, replaying the old parked approval is rejected because the vehicle state has changed. Those are policy decisions, not model decisions. DICE proposes the experience; the independent runtime decides what can appear and what can happen.",
     "0:45 point to parked; 0:59 point to driving; 1:10 point to refusal. Optionally start the silent 20-second clip and narrate over it; do not wait for the clip to finish before speaking. Go to slide 4 at 1:30.",
     "This cached host-owned charge chapter is separate from the recorded live Muse generation (case 03-4, 0:43–0:49 in the full cut). The drive transition uses simulated vehicle state; stale approval is a separate frozen Linux probe with verdict superseded-state. The integrated demo uses the portable Linux runtime; native QNX was tested separately in QEMU.")

s = page("04  /  REMEDIATION", "The Bot challenges its own work", 37)
txt(s, .56, 1.73, 12.2, .30, "EXCERPT FROM DEVIN SESSION LOG   /   DEC 12, 2026   /   UTC", 13, MINT, True)
for i, (title, lines, url, pr, pr_name) in enumerate([
    ("QNX · Admission tag", [
        ("17:53:53  /  FAILING TEST", "Unbound admission skipped the caller’s projection tag."),
        ("17:55:31  /  DIAGNOSIS", "“Starting: fix ProjectionRegistry::admit so unbound admit with a wrong tag refuses as projection-tampered”"),
        ("18:05:36  /  VERIFIED FIX", "Assurance loop independently reviewed PR 20; frozen suite no regression."),
    ], QNX, P20, "QNX PR #20"),
    ("AAOS · Malformed children", [
        ("17:53:53  /  FAILING TEST", "Non-list children silently accepted as empty Row."),
        ("18:07:13  /  DIAGNOSIS", "Non-list children and non-string child IDs → MALFORMED."),
        ("18:11:15  /  VERIFIED FIX", "Assurance loop independently verified."),
    ], AAOS, P113, "AAOS PR #113"),
]):
    x = .56 + i*6.18
    box(s, x, 2.14, 6.02, 4.56)
    txt(s, x+.21, 2.34, 5.6, .45, title, 22, INK, True)
    for j, (label, body) in enumerate(lines):
        y = 2.99 + .91*j
        txt(s, x+.21, y, 5.6, .24, label, 11, [GOLD, MUTED, MINT][j], True)
        txt(s, x+.21, y+.24, 5.57, .67, body, 14.5)
    txt(s, x+.21, 5.92, 5.57, .23, url, 9.3, MUTED, url=url)
    txt(s, x+.21, 6.23, 5.57, .25, pr_name, 12, MINT, True, url=pr)
foot(s, "Both failures come from the same Continuous Assurance discovery log", DISCOVERY)
note(s, "The Bot challenges its own work", "1:30–2:10",
     "The demo worked, but the Bot kept testing. First, assurance caught that QNX ignored the supplied tag in unbound mode. Devin made a mismatched tag fail admission, and a separate agent verified the regression. Second, Android accepted malformed children as an empty layout or coerced them into identifiers. Devin made those shapes fail closed, and assurance verified that fix too. The submission counted three fixes in the competition build and one on a separate hardening branch.",
     f"1:30–1:50 QNX {QNX}; 1:50–2:10 AAOS {AAOS}. Open at the pre-checked sections; do not scroll the full logs on stage. Fall back immediately to these log cards and the linked PRs. Mike can replace the cards with cleared, cropped live screenshots.",
     f"Discovery: {DISCOVERY}. Shared timestamp is the assurance report. QNX merged 18:07:11: “Squash-merged PR #20 into botopia as d0cd497 after CI went 8/8 green.” AAOS merged 18:15:34: “Squash-merged PR #113 into botopia as 354fd4f10 after all checks passed.” QNX PR originally noted native QNX pending; later independent assurance report recorded QNX in QEMU. See Q&A 3 for all four and the excluded human-reported fix.")

s = page("05  /  COMMERCIAL PATH", "From emulator to real vehicles")
for i, (label, body) in enumerate([
    ("TODAY", "AAOS emulator\nQNX in QEMU"),
    ("CRAWL", "Parked onboarding\nand feature discovery"),
    ("WALK", "One proposed OEM partner, program and controlled pilot"),
    ("RUN", "Reusable policy and Continuous Assurance in OEM workflows"),
]):
    panel(s, .56+3.10*i, 2.21, 2.91, 2.66, label, body, MINT if i == 0 else MUTED, 20)
txt(s, .56, 5.20, 12.2, .37, "PILOT MEASURES", 13, MINT, True)
txt(s, .56, 5.69, 12.2, .55, "Task completion  /  time to integrate  /  policy regression results", 23)
foot(s, "Proposed pathway · no OEM commitment, DICE deployment, vehicle validation or certification claimed.")
note(s, "From emulator to real vehicles", "2:10–2:45",
     "Today the evidence is from emulators, not vehicles. We would start with parked onboarding and feature discovery on an existing automotive platform. Then we’d seek one design partner, one program, and a controlled pilot with native integration and vehicle-specific validation. We’d measure task completion, integration time, and policy regressions. The opportunity is for automakers to reuse the policy runtime and assurance workflow instead of rebuilding safeguards for each new experience.",
     "Move left to right. Treat Crawl, Walk and Run as proposals. Advance at 2:45.",
     "[VERIFY] Mike: add an approved public source before claiming Dart production distribution or naming a customer. This version omits the claim. The AAOS cockpit used the portable Linux runtime; QNX was tested separately in QEMU. No pilot commitment.")

s = page("06  /  DELIVERY", "Mission delivered")
for i, (metric, body, qual) in enumerate([
    ("56", "delegated Devin sessions", "Dec 14 snapshot; direct and sub-delegated"),
    ("648", "real-time model attempts", "Shared development cases"),
    ("3 + 1", "competition + hardening fixes", "Hardening was not in the candidate"),
    ("0", "manual assurance execution steps", "Human direction, setup and approvals remained"),
]):
    x, y = .56+6.18*(i%2), 1.94+1.59*(i//2)
    box(s, x, y, 6.02, 1.42)
    txt(s, x+.17, y+.24, 1.91, .77, metric, 39, MINT, True)
    txt(s, x+2.05, y+.27, 3.77, .41, body, 14.5, INK, True)
    txt(s, x+2.05, y+.76, 3.77, .48, qual, 11.5, MUTED)
txt(s, .56, 5.54, 12.2, .55, "AI proposes. The vehicle decides.", 32, INK, True)
txt(s, .56, 6.18, 12.1, .44, "Devin continuously improves the engineering behind both.", 20, MINT)
foot(s, "Frozen submission evidence · simulated and emulated validation only", P120)
note(s, "Mission delivered", "2:45–3:00",
     "The Bot delivered a concierge prototype, reusable policy, and automated assurance. AI proposes. The vehicle decides. Devin continuously improves the engineering behind both. That’s the Dart and Devin thesis.",
     "Hold on the close. Stop speaking at or before 3:00. Advance to the appendix only for a question.",
     "56 = 49 direct + 7 sub-delegated descendants as of Dec 14 16:10 UTC, including 4 early exits and 6 still running. 648 = 9 × 72, mixed v2.2/v2.3, 10-second gateway deadline including transport and serving, separate 25-second lane excluded. 3 candidate fixes + 1 separate hardening fix; human-reported PR #39 excluded. Zero applies only to execution of the reported assurance workflow.")

s = page("Q&A 01  /  BENCHMARK", "ConciergeBench: what the numbers mean", 33)
txt(s, .56, 1.81, 12.2, .54, "9 configurations  /  7 vendors  /  648 real-time attempts", 27, MINT, True)
for i, (label, body) in enumerate([
    ("METHOD", "72 attempts per configuration. Shared development cases and a ten-second gateway deadline."),
    ("POLICY AND HARD GATES", "Sonnet Low: 9 hard gates; separately, 17/26 restricted responses proposed forbidden UI."),
    ("LATENCY AND RELIABILITY", "Grok Low: 9/72 deadline failures, all parked. 5.45 s median for live responses."),
]):
    panel(s, .56+4.13*i, 2.80, 3.96, 2.79, label, body, MINT, 17)
txt(s, .56, 5.88, 12.2, .83, "Proposals ≠ rendered outcomes. Latency includes transport and serving.\nMixed v2.2/v2.3; 25-second lane excluded. Not a ranking or certification.", 15.5, MUTED)
foot(s, "Archived development comparison · a2ui-qnx PR #44 (private)", P44)
note(s, "ConciergeBench", "Q&A",
     "We tested nine configurations on shared development cases under one gateway deadline. Latency includes delivery overhead. Hard gates check mandatory constraints and are separate from forbidden UI counts. Those count proposals the policy blocks, not unsafe screens. This is development evidence, not a ranking.",
     "Use for model substitution and methodology questions.",
     "Vendors: Meta, Google, Cognition, Anthropic, xAI, NVIDIA, OpenAI. Mixed versions: Haiku, Grok and Nemotron v2.3; other lanes v2.2. Hard-gate outcomes (e.g. speech length or unsupported action claims) and transport/deadline failures are separate; latency percentiles summarize successful completions, not timeouts. Nemotron had four live responses, too few for useful quality or latency conclusions. The earlier Muse-only AAOS comparison was five prompts on one model, a different series.")

s = page("Q&A 02  /  ARCHITECTURE", "Probabilistic UI. Deterministic policy.", 35)
for i, (label, body, acc) in enumerate([
    ("INPUT", "Driver intent + context", MUTED),
    ("PROPOSE", "Model → A2UI component proposal", MUTED),
    ("DECIDE", "Independent Dart Automotive Agent Policy Runtime", MINT),
    ("RENDER", "Native Android Automotive HMI", MUTED),
]):
    y = 1.91+i*1.02
    box(s, .57, y, 7.30, .88, CARD, LINE)
    txt(s, .78, y+.29, 1.16, .30, label, 12, acc, True)
    txt(s, 2.0, y+.22, 5.65, .57, body, 19, INK)
    if i < 3:
        txt(s, 4.08, y+.85, .23, .23, "↓", 12, MUTED)
panel(s, 8.19, 2.30, 4.57, 1.22, "TRUSTED VEHICLE STATE → POLICY", "Independent of the model", MINT, 15)
panel(s, 8.19, 3.81, 4.57, 2.00, "CONTINUOUS ASSURANCE", "Model evaluation\nPolicy regression\nNative execution", MINT, 17)
foot(s, "Integrated demo: portable Linux policy runtime · native QNX tested separately in QEMU.")
note(s, "Architecture", "Q&A",
     "The model composes an A2UI proposal from the component catalog. The runtime takes trusted vehicle state independently and decides what to admit. The native Android Automotive host renders the allowed result. Continuous Assurance checks models and policy separately. Native QNX was tested separately in QEMU.",
     "Point to the state path entering policy, not the model. Diagram adapted from the polished cut at 0:36.")

s = page("Q&A 03  /  FIX LEDGER", "Which fixes shipped in the candidate?")
for i, (label, body, url) in enumerate([
    ("QNX #20  /  COMPETITION", "Unbound caller-tag verification", P20),
    ("AAOS #113  /  COMPETITION", "Malformed children fail closed", P113),
    ("QNX #25  /  COMPETITION", "Raw NUL parser handling", REPO+"a2ui-qnx/pull/25"),
    ("QNX #40  /  SEPARATE HARDENING", "Touch targets under driving restrictions", REPO+"a2ui-qnx/pull/40"),
]):
    x, y = .56+6.18*(i%2), 2.06+1.64*(i//2)
    panel(s, x, y, 6.01, 1.39, label, body, GOLD if i == 3 else MINT, 20, url=url)
txt(s, .56, 5.75, 12.2, .55, "Independent verification; assurance-suite and sealed-challenge findings.", 22)
foot(s, "Human-reported hardening PR #39 and grader/process changes are excluded from these counts.", P120)
note(s, "Defect remediation", "Q&A",
     "The assurance suites uncovered the tag and malformed-child issues. A sealed challenge uncovered the raw NUL parser issue. Each competition fix was verified by an agent other than its author. The driving touch fix was on hardening only; the separate human-reported fix is excluded.",
     "Open an authorized PR only if asked. Do not mix branch evidence.",
     "QNX #40 is the hardening fix counted in submission; QNX #37 in sessions.md is not the counted defect. Source: frozen METRICS.md and polished evidence manifest.")

s = page("Q&A 04  /  AUTONOMY", "What was autonomous?")
panel(s, .56, 2.10, 5.97, 2.87, "PEOPLE", "Defined the mission and boundaries. Helped set up the environment and gave direction and approvals.", MUTED, 23)
panel(s, 6.79, 2.10, 5.97, 2.87, "DEVIN BOTS", "Dartbot delegated. The Product Engineer coordinated implementation, tests, fixes and independent verification.", MINT, 23)
txt(s, .56, 5.46, 12.2, .55, "Zero manual steps applies to execution of the reported assurance workflow.", 22, MINT, True)
foot(s, "Automation of execution is not absence of human oversight.", P120)
note(s, "Autonomy boundaries", "Q&A",
     "Mike set the mission and constraints and retained direction and approvals. Dartbot delegated, and the Product Engineer coordinated engineering and verification. People also helped with setup. Zero manual steps refers only to execution of the reported assurance workflow. It does not mean no human involvement.",
     "Use when asked about humans in the loop. Keep the workflow denominator explicit.",
     "Frozen submission separately records hands-on Outpost setup/restart and one externally authored guest-client commit.")

s = page("Q&A 05  /  PILOT DESIGN", "What would a pilot prove?")
for i, (label, body) in enumerate([
    ("SCOPE", "One proposed partner and vehicle program. Parked onboarding and feature discovery first."),
    ("MEASURE", "Task completion, response latency, integration time and blocking-policy regressions."),
    ("EXPAND IF IT WORKS", "Compare effort to a fixed-screen baseline. Reuse policy gates across features and programs."),
]):
    panel(s, .56+4.13*i, 2.25, 3.96, 3.00, label, body, MINT, 20)
txt(s, .56, 5.77, 12.2, .54, "Set thresholds with the partner before the integration starts.", 24, MINT)
foot(s, "Proposed evaluation, not a customer commitment or shipped business outcome.")
note(s, "Commercialization", "Q&A",
     "We’d propose a narrow parked pilot, agree thresholds up front, and compare task completion and integration effort against the existing experience. We’d also measure deadline performance and policy regressions. If the evidence supports it, the same safeguards could extend to more features and programs.",
     "Do not name an OEM or imply a signed commitment.")

s = page("Q&A 06  /  SAFETY", "Emulator evidence is not vehicle validation", 32)
panel(s, .56, 2.07, 5.97, 3.37, "WHAT WAS TESTED", "JVM and portable Linux runs. An AAOS emulator with simulated vehicle signals. Native QNX binaries in QEMU.", MINT, 23)
panel(s, 6.79, 2.07, 5.97, 3.37, "BEFORE ROAD USE", "Vehicle-specific state integration and HMI validation. OEM cybersecurity, functional safety and homologation review.", GOLD, 23)
txt(s, .56, 5.88, 12.2, .52, "No real-vehicle validation, ASIL determination or certification claimed.", 22, MINT)
foot(s, "Integrated AAOS recording uses portable Linux policy; native QNX was exercised separately.")
note(s, "Safety limitations", "Q&A",
     "This is simulated and emulated evidence, not vehicle validation or certification. An OEM integration would need trustworthy vehicle signals, native testing on the target, and vehicle-specific distraction validation. The applicable cybersecurity, functional safety, and homologation processes would still have to be completed.",
     "Do not extrapolate a passing test corpus to safety guarantees.")

s = page("Q&A 07  /  ENGINEERING ECONOMICS", "Measure throughput, then compare cost", 35)
panel(s, .56, 2.15, 5.97, 3.46, "OBSERVED OUTPUT", "Parallel implementation and verification. A prototype, a reusable policy runtime and a repeatable assurance workflow.", MINT, 22)
panel(s, 6.79, 2.15, 5.97, 3.46, "FAIR BASELINE", "Compare the same work at the same quality bar. Count engineer hours, review, setup, reruns and tooling costs.", MUTED, 22)
foot(s, "No published, verified consumption or like-for-like labor baseline in the submission.", P120)
note(s, "Devin economics", "Q&A",
     "The observed output is a prototype and an assurance workflow with independent checks. We don’t have a publishable credit total or measured manual baseline here. For a fair comparison, count implementation, review, setup and retest hours against the same acceptance criteria and include tooling costs.",
     "If approved verified consumption becomes available, give the dated scope, not a budget or a dollar conversion. Do not present a speculative estimate as measured.",
     "[VERIFY] Approved scoped Devin consumption from the account consumption page; the repo explicitly does not publish it. [VERIFY] Manual comparison inputs: same scope, staffing, quality bar and comparable human time logs. Estimate person-hours as the sum of task, review, setup and rerun hours, excluding parallel overlap only for calendar-time comparisons; no empirical inputs are supplied.")


def write_script():
    rows = ["# DICE — speaker script", "",
            "Spoken text only counts toward timing; cues and evidence are not spoken.",
            "Estimates use 130 words/minute. Stopwatch rehearsal is still required.", "",
            "| Slide | Stage slot | Words | Estimated speaking time |",
            "| --- | --- | ---: | ---: |"]
    for i, (title, slot, words, _, _) in enumerate(NOTES[:6], 1):
        n = word_count(words)
        rows.append(f"| {i}. {title} | {slot} | {n} | {n*60/130:.1f}s |")
    total = sum(word_count(entry[2]) for entry in NOTES[:6])
    rows.extend([f"| **Total** | **3:00 ceiling** | **{total}** | **{total*60/130:.1f}s** |", ""])
    for i, (title, slot, words, cue, evidence) in enumerate(NOTES, 1):
        rows.extend([f"## {i}. {title}", "", f"{slot} · {word_count(words)} words · "
                     f"{word_count(words)*60/130:.1f}s estimated", "", words, "",
                     f"**Cue (not spoken):** {cue}", ""])
        if evidence:
            rows.extend([f"**Evidence / qualifiers (not spoken):** {evidence}", ""])
    (ROOT / "SPEAKER-NOTES.md").write_text("\n".join(rows), encoding="utf-8")


if __name__ == "__main__":
    DECK.save(ROOT / "DICE-BOTOPIA-finalist.pptx")
    write_script()
