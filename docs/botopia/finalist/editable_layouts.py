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

from io import BytesIO

from PIL import Image, ImageDraw
from pptx.dml.color import RGBColor
from pptx.enum.shapes import MSO_CONNECTOR, MSO_SHAPE
from pptx.enum.text import MSO_ANCHOR, MSO_AUTO_SIZE, PP_ALIGN
from pptx.oxml.xmlchemy import OxmlElement
from pptx.util import Pt


BG = "0F181F"
WHITE = "F4F5FA"
MINT = "71D6B5"
MUTED = "A9BECC"
PANEL = "233647"
RULE = "253644"
AMBER = "F2B465"


def px(value):
    return Pt(value / 2)


class Layout:
    def __init__(self, slide, frame):
        self.slide = slide
        self.shapes = slide.shapes
        self.frame = frame
        slide.background.fill.solid()
        slide.background.fill.fore_color.rgb = RGBColor.from_string(BG)

    def text(self, x, y, w, label, size, color=WHITE, *, bold=False,
             align=PP_ALIGN.LEFT, font="Inter", name=None):
        shape = self.shapes.add_textbox(px(x), px(y - size * 0.65), px(w), px(size * 1.3))
        shape.name = name or (label if isinstance(label, str) else "Styled text")
        frame = shape.text_frame
        frame.margin_left = frame.margin_right = frame.margin_top = frame.margin_bottom = 0
        frame.auto_size = MSO_AUTO_SIZE.NONE
        frame.word_wrap = False
        frame.vertical_anchor = MSO_ANCHOR.MIDDLE
        p = frame.paragraphs[0]
        p.alignment = align
        pieces = ((label, color, bold),) if isinstance(label, str) else label
        for content, ink, weight in pieces:
            run = p.add_run()
            run.text = content
            run.font.name = font
            run.font.size = px(size)
            run.font.bold = weight
            run.font.color.rgb = RGBColor.from_string(ink)

    def center(self, x, y, w, label, size, color=WHITE, **kwargs):
        self.text(x, y, w, label, size, color, align=PP_ALIGN.CENTER, **kwargs)

    def box(self, x, y, w, h, fill, radius, border=None, weight=2, *, group=None):
        kind = MSO_SHAPE.ROUNDED_RECTANGLE if radius else MSO_SHAPE.RECTANGLE
        shapes = self.shapes if group is None else group.shapes
        shape = shapes.add_shape(kind, px(x), px(y), px(w), px(h))
        shape.fill.solid()
        shape.fill.fore_color.rgb = RGBColor.from_string(fill)
        shape.line.fill.background()
        if radius:
            shape.adjustments[0] = radius / min(w, h)
        if border:
            shape.line.color.rgb = RGBColor.from_string(border)
            shape.line.width = px(weight)
        return shape

    def line(self, x1, y1, x2, y2, color=RULE, weight=2, arrow=False):
        shape = self.shapes.add_connector(MSO_CONNECTOR.STRAIGHT, px(x1), px(y1), px(x2), px(y2))
        shape.line.color.rgb = RGBColor.from_string(color)
        shape.line.width = px(weight)
        if arrow:
            end = OxmlElement("a:tailEnd")
            end.set("type", "arrow")
            end.set("w", "lg")
            end.set("len", "med")
            shape.line._get_or_add_ln().append(end)
        return shape

    def picture(self, image, name, x, y):
        data = BytesIO()
        image.save(data, format="PNG")
        shape = self.shapes.add_picture(data, px(x), px(y), px(image.width), px(image.height))
        shape.name = name

    def crop(self, name, x, y, w, h, *, radius=0, ink=None, backdrop=BG):
        image = self.frame.crop((x, y, x + w, y + h))
        if radius:
            mask = Image.new("L", (w * 3, h * 3))
            ImageDraw.Draw(mask).rounded_rectangle((0, 0, w * 3 - 1, h * 3 - 1),
                                                   radius=radius * 3, fill=255)
            image.putalpha(mask.resize((w, h), Image.Resampling.LANCZOS))
        if ink:
            green = int(ink[2:4], 16)
            background = int(backdrop[2:4], 16)
            mask = image.getchannel("G").point(
                lambda value: max(0, min(255, (value - background - 4) * 255 / (green - background - 4)))
            )
            image = Image.new("RGB", (w, h), "#" + ink)
            image.putalpha(mask)
        self.picture(image, name, x, y)

    def chapter(self, number, label, title=None, size=57):
        self.text(96, 79, 52, number, 27, MINT, bold=True)
        self.line(152, 79, 206, 79, MINT, 3)
        self.text(229, 79, 330, label, 26, MUTED, bold=True)
        if title:
            self.text(96, 163, 1728, title, size, bold=True)


def cover(c, _):
    c.crop("Dart logo", 96, 73, 92, 92, radius=23)
    c.text(212, 117, 45, "×", 40, MUTED, bold=True)
    c.crop("Cognition symbol", 268, 73, 84, 92, ink=WHITE)
    c.text(384, 116, 470, "Botopia NYC", 38, bold=True)
    c.text(96, 343, 500, "DICE", 96, bold=True)
    c.text(96, 460, 950, "The generative car concierge", 56)
    c.text(96, 696, 820, "Probabilistic UI.", 58, MUTED)
    c.text(96, 772, 850, "Deterministic Policy.", 58, MINT, bold=True)
    c.crop("Devin otter photograph", 1074, 120, 750, 840, radius=26)


def problem(c, _, *, title):
    c.chapter("01", "PROBLEM", title)
    c.text(96, 255, 650, "Hand-coded experiences", 41, bold=True)
    c.text(816, 255, 1008, "Composed around intent", 41, MINT, bold=True)
    for i, label in enumerate(("Navigation", "Media", "Charging", "Weather", "Settings", "Services")):
        x, y = 96 + 315 * (i % 2), 309 + 195 * (i // 2)
        c.box(x, y, 299, 177, PANEL, 16).name = f"{label} card"
        c.crop(f"{label} icon", x + 120, y + 26, 60, 62, ink=MUTED, backdrop=PANEL)
        c.center(x, y + 126, 299, label, 36)
    c.center(710, 589, 98, "vs", 30, MUTED, bold=True)
    c.crop("Parked native AAOS emulator capture", 816, 309, 1008, 567)
    c.text(96, 905, 614, "Concept illustration", 25, MUTED)
    c.text(816, 905, 1008, "Native AAOS capture  ·  Simulated vehicle state", 25, MUTED)


def mission(c, _):
    c.chapter("02", "SOLUTION", "A generative concierge with reusable safeguards")
    c.crop("Dartbot avatar", 96, 305, 192, 192, radius=38)
    c.crop("AIDV avatar", 96, 631, 192, 192, radius=38)
    c.text(324, 365, 560, "Dartbot", 48, bold=True)
    c.text(324, 443, 550, "Devin Chief of Staff", 37, MUTED)
    c.line(193, 519, 193, 610, MINT, 4, arrow=True)
    c.text(230, 563, 400, "Delegates to", 32, MINT, bold=True)
    c.text(324, 688, 552, "AIDV Product Engineer", 48, bold=True)
    c.text(324, 769, 450, "Devin Bot", 37, MUTED)
    c.line(877, 303, 877, 827)
    c.text(924, 344, 900, "Mission handoff", 37, MINT, bold=True)
    c.crop("Devin session: original forwarded creation request", 924, 392, 900, 106)
    c.text(924, 667, 900, "Setup confirmation", 37, MINT, bold=True)
    c.crop("Devin session: original setup acknowledgment", 924, 718, 900, 100)


def architecture(c, _):
    c.chapter("02", "SOLUTION", "Probabilistic UI. Deterministic Policy.")
    x, w = 470, 952
    for y, h in [(248, 82), (374, 133), (551, 166), (761, 111)]:
        c.box(x, y, w, h, PANEL, 14, MINT if y == 551 else None, 3)
    for y in [335, 512, 723]:
        c.line(947, y, 947, y + 30, MUTED, 4, arrow=True)
    c.center(x, 289, w, "Driver intent and context", 38, bold=True)
    c.center(x, 411, w, "Probabilistic generation", 39, bold=True)
    c.center(x, 470, w, "Foundation models  →  A2UI", 34, MUTED)
    c.center(96, 606, 270, "Trusted vehicle", 36, bold=True)
    c.center(96, 652, 270, "state", 36, bold=True)
    c.line(392, 635, 458, 635, MINT, 4, arrow=True)
    c.center(x, 590, w, "Deterministic enforcement", 37, bold=True)
    c.center(x, 636, w, "Dart Automotive Agent Policy Runtime", 42, MINT, bold=True)
    c.center(x, 687, w, "QNX native target", 30, MUTED)
    c.center(x, 795, w, "Native HMI", 38, bold=True)
    c.center(x, 843, w, "Android Automotive OS", 32, MUTED)
    c.line(1463, 249, 1488, 249, MINT, 4)
    c.line(1463, 249, 1463, 872, MINT, 4)
    c.line(1463, 872, 1488, 872, MINT, 4)
    c.center(1510, 429, 294, "Dart Continuous", 37, MINT, bold=True)
    c.center(1510, 483, 294, "Assurance", 37, MINT, bold=True)
    for y, label in [(575, "Model evaluation"), (621, "Policy regression"), (673, "Native execution")]:
        c.center(1510, y, 294, label, 31)
    c.center(96, 905, 1728, "Prototype on portable Linux  ·  Native QNX tested separately in QEMU", 26, MUTED)


def cockpit(c, _, *, state):
    c.crop(f"Cached DICE AAOS recording · {state}", 240, 64, 1440, 810)
    c.text(96, 907, 200, state, 28, MINT, bold=True)
    c.text(328, 905, 900, "Cached DICE recording  ·  AAOS emulator  ·  Simulated driving  ·  1×", 25, MUTED)
    c.text(1200, 906, 624, "Big Buck Bunny © Blender Foundation, CC BY 3.0", 24, MUTED, align=PP_ALIGN.RIGHT)


def defects(c, _):
    c.chapter("05", "OUTCOMES", "Four defects and their impact", 64)
    rows = (
        ("Wrong verification tag", "Screen still accepted"),
        ("Invalid component list", "Malformed layout accepted"),
        ("Embedded null byte", "Parser stopped too soon"),
        ("Hidden button", "Guest request still approved"),
    )
    for i, (finding, impact) in enumerate(rows):
        y = 328 + 150 * i
        c.crop(f"{finding} icon", 127, y - 31, 62, 62, ink=MINT)
        c.text(228, y - 4, 560, finding, 44, MINT, bold=True)
        c.line(793, y + 1, 866, y + 1, MUTED, 4, arrow=True)
        c.text(932, y - 3, 890, impact, 44)
        if i < len(rows) - 1:
            c.line(96, y + 75, 1824, y + 75)


def probe_line(first_key, value, second_key, outcome, outcome_color):
    return (
        ("{", WHITE, False), (f'"{first_key}"', "645AF8", True), (":", WHITE, False),
        (f'"{value}"', "00D514", False), (",", WHITE, False),
        (f'"{second_key}"', "645AF8", True), (":", WHITE, False),
        (outcome, outcome_color, False), ("}", WHITE, False),
    )


def hardening(c, _):
    c.chapter("05", "OUTCOMES", "Hidden doesn't mean disabled.", 62)
    c.text(96, 243, 1728, "A guest app requests “Open” during simulated driving.", 36, MUTED)
    cards = (
        (96, AMBER, "Before · Devin review", "The rule only hid the button.", "ALLOW",
         "Permission granted", "Baseline probe  ·  Button still present", "true"),
        (980, MINT, "After · Verified fix", "The rule now blocks the request too.", "REFUSE",
         "Permission denied", "Fixed probe  ·  Button removed", "false"),
    )
    for x, ink, label, finding, decision, permission, qualifier, token in cards:
        c.box(x, 298, 844, 328, PANEL, 20).name = label
        c.crop(f"{label} icon", x + 38, 327, 48, 48, ink=ink, backdrop=PANEL)
        c.text(x + 108, 350, 696, label, 36, ink, bold=True)
        c.text(x + 40, 441, 764, finding, 38)
        c.text(x + 36, 545, 320, decision, 76, ink, bold=True)
        c.text(x + 364, 544, 454, permission, 34)
        c.center(x, 687, 844, qualifier, 27, MUTED, bold=True)
        c.box(x + 8, 728, 828, 70, "0B0F13", 10).name = f"{decision} probe background"
        c.center(x + 8, 763, 828, probe_line("decision", decision, "actionToken", token, WHITE),
                 30, font="Courier New", name=f"Recorded probe: {decision}")
    c.center(96, 862, 1728, "Independent review   →   Fix   →   Verification", 34, bold=True)


def benchmark(c, _):
    c.chapter("04", "CONCIERGEBENCH", "Different models. Same requirements.")
    c.text(96, 245, 1130, "9 configurations  ·  7 vendors  ·  648 realtime attempts", 36, MINT, bold=True)
    c.text(1260, 245, 564, "10s deadline including transport", 31, MUTED, bold=True, align=PP_ALIGN.RIGHT)
    c.text(96, 335, 500, "Model configuration", 31, MUTED, bold=True)
    columns = [(764, 270), (1025, 202), (1242, 236), (1627, 388)]
    headers = (
        ("Conditional score", "avg. per response"),
        ("Checks", "passed / total"),
        ("Live responses", "out of 72"),
        ("Forbidden UI proposals", "in restricted responses"),
    )
    for (x, w), (first, second) in zip(columns, headers):
        c.center(x - w / 2, 316, w, first, 29, MUTED, bold=True)
        c.center(x - w / 2, 350, w, second, 29, MUTED, bold=True)
    c.line(96, 384, 1824, 384, RULE, 3)
    rows = (
        ("Gemini 4 Hydrogen", "100.0", "406/406", "71/72", "0/26"),
        ("Muse Spark 1.3", "99.5", "403/405", "71/72", "0/26"),
        ("GPT-6.1 Terra", "99.2", "406/410", "72/72", "0/26"),
        ("Grok 4.7 Low", "99.2", "363/366", "63/72", "0/26"),
        ("Claude Haiku 5.5 Low", "97.7", "389/400", "70/72", "8/26"),
        ("GPT-6 Luna", "97.5", "394/406", "71/72", "0/26"),
        ("SWE-2.1 Low", "97.3", "346/357", "62/72", "2/24"),
        ("Claude Sonnet 5.5 Low", "94.6", "370/396", "69/72", "17/26"),
        ("Nemotron 3.5 Lightning", "n/a", "20/21", "4/72", "n/a"),
    )
    for i, (model, *data) in enumerate(rows):
        y = 424 + 57 * i
        c.crop(f"{model} · provider avatar", 96, y - 22, 46, 46, radius=23)
        c.text(164, y, 450, model, 36)
        for col, ((x, w), label) in enumerate(zip(columns, data)):
            color = MUTED if label == "n/a" else AMBER if label == "17/26" else WHITE
            c.center(x - w / 2, y, w, label, 36 if col in (0, 3) else 33,
                     color, bold=col == 0 or label == "17/26")
    c.text(1310, 595, 240, "9 parked timeouts", 23, AMBER, bold=True)


def outcome(c, _):
    c.chapter("05", "OUTCOMES", "A working concierge. Reusable safeguards.", 59)
    columns = (
        (96, "DICE native", "generative concierge"),
        (684, "Dart Automotive Agent", "Policy Runtime"),
        (1272, "ConciergeBench /", "Continuous Assurance"),
    )
    for x, first, second in columns:
        c.center(x, 289, 552, first, 38, bold=True)
        c.center(x, 340, 552, second, 38, bold=True)
    c.crop("Parked native AAOS emulator capture", 96, 389, 552, 310)
    c.box(684, 389, 552, 310, "000000", 9).name = "QNX test terminal"
    c.text(708, 497, 504, "/proc/boot/test_endpoint: PASS", 27, font="Courier New")
    c.text(708, 530, 504, "QNX-ITEST PASS", 27, font="Courier New")
    c.center(684, 617, 552, "Separate QNX / QEMU test", 25, MUTED)
    c.box(1272, 389, 552, 310, PANEL, 9).name = "Live responses chart background"
    c.text(1302, 431, 300, "Live responses", 29, bold=True)
    counts = (71, 71, 72, 63, 70, 71, 62, 69, 4)
    attempts = 72
    c.text(1584, 431, 208, f"{sum(counts)} / {len(counts) * attempts}", 33, MINT,
           bold=True, align=PP_ALIGN.RIGHT)
    chart = c.shapes.add_group_shape()
    chart.name = "Live responses chart · one tick per attempt"
    for row, live in enumerate(counts):
        for attempt in range(attempts):
            c.box(1299 + attempt * 7, 474 + row * 17, 5, 12,
                  MINT if attempt < live else "526A77", 2, group=chart)
    c.center(1272, 659, 552, f"{len(counts)} configurations × {attempts} attempts", 26)
    c.line(96, 743, 1824, 743)
    for x, count, label, start, width in (
        (96, "56", "delegated sessions", 209, 450),
        (718, "4", "defects fixed", 788, 340),
        (1200, "0", "manual assurance execution steps", 1269, 555),
    ):
        c.text(x, 836, 116, count, 73, MINT, bold=True)
        c.text(start, 839, width, label, 30, bold=True)


def close(c, media):
    with Image.open(media / "close-cabin.webp") as image:
        cabin = image.crop((0, 100, 2400, 1450)).resize((1920, 1080), Image.Resampling.LANCZOS)
        c.picture(cabin, "Dart Weather cabin background", 0, 0)
    c.crop("Dart logo", 906, 67, 108, 108, radius=27)
    c.box(364, 205, 1192, 691, "090C12", 34, "5D666D", 3).name = "Cockpit bezel"
    c.crop("Parked native AAOS emulator capture", 384, 225, 1152, 648)
    c.center(96, 966, 1728, (
        ("Probabilistic UI. ", WHITE, True), ("Deterministic Policy.", MINT, True)
    ), 75.5, name="Closing title")


def generation(c, _, *, state):
    c.chapter("03", "DEMO")
    c.center(390, 78, 1140, "“How far away is the charger in the Queens Center preview?”", 36, bold=True)
    c.crop(f"{state} model-generated AAOS capture", 288, 117, 1344, 756)
    c.center(96, 905, 1728, "Model-generated response  ·  AAOS emulator  ·  Simulated vehicle state", 26, MUTED)


def refusal(c, _):
    c.chapter("03", "DEMO", "Previous approval rejected", 64)
    for x, state, decision, ink in [(96, "Parked", "Approved", MINT), (1038, "Driving", "Rejected", AMBER)]:
        c.box(x, 320, 786, 240, PANEL, 22).name = state + " card"
        c.crop(state + " icon", x + 54, 389, 102, 102, ink=ink, backdrop=PANEL)
        c.text(x + 202, 390 if x == 96 else 387, 570, state, 39, bold=True)
        c.text(x + 202, 473, 570, decision, 66, ink, bold=True)
    c.line(905, 441, 1015, 441, WHITE, 4, arrow=True)
    c.center(96, 651, 1728, "The state changed. The parked approval no longer applies.", 39)
    c.box(179, 732, 1562, 138, "0B0F13", 16).name = "Recorded probe background"
    for y, step, admit in [(778, "parked-admit", "allow"), (826, "replayed-parked-admit", "superseded-state")]:
        c.text(233, y, 1465, probe_line("step", step, "admit", f'"{admit}"', "00D514"),
               40.7, font="Courier New", name=f"Recorded probe: {step}")
