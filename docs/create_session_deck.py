"""
PortfolioPulse — Claude Code Working Session Educational Deck
Reconstructs the real prompts + outputs as a visual story
v2: Extended with Deep System Design (Yahoo Finance research + architecture lock)
    and Test-Driven Development strategy slides
"""
from pptx import Presentation
from pptx.util import Inches, Pt
from pptx.dml.color import RGBColor
from pptx.enum.text import PP_ALIGN

# ── Palette ───────────────────────────────────────────────────────────────────
BG          = RGBColor(0x0F, 0x17, 0x2A)   # deep navy-black
CARD        = RGBColor(0x16, 0x24, 0x3E)   # card bg
CARD2       = RGBColor(0x1C, 0x2E, 0x4A)   # slightly lighter card
USER_CARD   = RGBColor(0x0D, 0x2B, 0x45)   # user prompt bg
CLAUDE_CARD = RGBColor(0x12, 0x33, 0x24)   # claude response bg (dark green tint)
NOTE_CARD   = RGBColor(0x2A, 0x1F, 0x0A)   # teaching note bg (amber tint)

# Phase accent colours
C_REQ  = RGBColor(0x00, 0xC9, 0xA7)   # teal — requirements phase
C_TECH = RGBColor(0xFF, 0xB7, 0x00)   # amber — tech design phase
C_DEEP = RGBColor(0xA7, 0x8B, 0xFA)   # violet — deep system design phase
C_META = RGBColor(0xFF, 0x6B, 0x6B)   # coral — meta / teaching moments

WHITE  = RGBColor(0xFF, 0xFF, 0xFF)
MUTED  = RGBColor(0x8A, 0xA4, 0xBF)
DARK   = RGBColor(0x0F, 0x17, 0x2A)

prs = Presentation()
prs.slide_width  = Inches(13.33)
prs.slide_height = Inches(7.5)
BLANK = prs.slide_layouts[6]


# ══ helpers ══════════════════════════════════════════════════════════════════

def bg(slide):
    r(slide, 0, 0, 13.33, 7.5, BG)

def r(slide, l, t, w, h, color):
    s = slide.shapes.add_shape(1, Inches(l), Inches(t), Inches(w), Inches(h))
    s.fill.solid(); s.fill.fore_color.rgb = color
    s.line.fill.background()
    return s

def tx(slide, text, l, t, w, h, sz=11, bold=False, color=WHITE,
        align=PP_ALIGN.LEFT, italic=False, wrap=True):
    box = slide.shapes.add_textbox(Inches(l), Inches(t), Inches(w), Inches(h))
    tf = box.text_frame; tf.word_wrap = wrap
    p = tf.paragraphs[0]; p.alignment = align
    run = p.add_run(); run.text = text
    run.font.size = Pt(sz); run.font.bold = bold
    run.font.italic = italic; run.font.color.rgb = color
    run.font.name = "Calibri"
    return box

def divider(slide, t, color=C_REQ):
    r(slide, 0.07, t, 13.19, 0.035, color)

def phase_badge(slide, label, l, t, color):
    r(slide, l, t, len(label)*0.085 + 0.3, 0.32, color)
    tx(slide, label, l + 0.12, t + 0.03, len(label)*0.085 + 0.1, 0.27,
       sz=9, bold=True, color=DARK)

def header_band(slide, title, subtitle, phase_label, phase_color, slide_num):
    r(slide, 0, 0, 0.07, 7.5, phase_color)
    r(slide, 0.07, 0, 13.26, 1.05, CARD)
    tx(slide, title, 0.3, 0.07, 9, 0.52, sz=26, bold=True, color=WHITE)
    tx(slide, subtitle, 0.32, 0.62, 8, 0.37, sz=12, italic=True, color=MUTED)
    phase_badge(slide, phase_label, 0.32, 0.07, phase_color)
    tx(slide, slide_num, 11.5, 0.1, 1.7, 0.3, sz=9, bold=True,
       color=phase_color, align=PP_ALIGN.RIGHT)
    r(slide, 0.07, 1.05, 13.26, 0.04, phase_color)


def prompt_card(slide, l, t, w, h, prompt_text, label="USER PROMPT"):
    r(slide, l, t, w, h, USER_CARD)
    r(slide, l, t, 0.06, h, C_REQ)
    tx(slide, f"👤  {label}", l+0.12, t+0.08, w-0.2, 0.25,
       sz=8, bold=True, color=C_REQ)
    tx(slide, prompt_text, l+0.12, t+0.35, w-0.2, h-0.42,
       sz=9.5, color=WHITE, italic=True, wrap=True)

def response_card(slide, l, t, w, h, response_text, label="CLAUDE RESPONSE"):
    r(slide, l, t, w, h, CLAUDE_CARD)
    r(slide, l, t, 0.06, h, C_TECH)
    tx(slide, f"✦  {label}", l+0.12, t+0.08, w-0.2, 0.25,
       sz=8, bold=True, color=C_TECH)
    tx(slide, response_text, l+0.12, t+0.35, w-0.2, h-0.42,
       sz=9.5, color=WHITE, wrap=True)

def teaching_note(slide, l, t, w, h, text):
    r(slide, l, t, w, h, NOTE_CARD)
    r(slide, l, t, w, 0.05, C_META)
    tx(slide, "💡  TEACHING MOMENT", l+0.12, t+0.1, w-0.2, 0.25,
       sz=8, bold=True, color=C_META)
    tx(slide, text, l+0.12, t+0.38, w-0.2, h-0.45,
       sz=9.5, color=WHITE, italic=True, wrap=True)


# ══════════════════════════════════════════════════════════════════════════════
# SLIDE 1 — COVER
# ══════════════════════════════════════════════════════════════════════════════
s = prs.slides.add_slide(BLANK); bg(s)
r(s, 0, 0, 0.07, 7.5, C_REQ)

# Central content block
r(s, 1.5, 1.4, 10.33, 4.6, CARD)
r(s, 1.5, 1.4, 10.33, 0.07, C_REQ)

tx(s, "INTENT-FIRST PROMPTING WITH CLAUDE CODE",
   1.7, 1.6, 9.8, 0.55, sz=9, bold=True, color=C_REQ, align=PP_ALIGN.CENTER)
tx(s, "Building PortfolioPulse: A Real Working Session",
   1.7, 2.18, 9.8, 0.7, sz=30, bold=True, color=WHITE, align=PP_ALIGN.CENTER)
tx(s, "How spending more time in Plan Mode leads to less time debugging",
   1.7, 2.95, 9.8, 0.4, sz=14, italic=True, color=MUTED, align=PP_ALIGN.CENTER)

r(s, 3.5, 3.55, 6.33, 0.035, C_REQ)

# Six phase pills
C_TDD  = RGBColor(0x00, 0xD4, 0xFF)   # cyan — TDD phase
C_IMPL = RGBColor(0x4A, 0xDE, 0x80)   # green — implementation/agentic build phase
phases = [
    (C_REQ,  "Phase 1", "Requirements\nDiscovery"),
    (C_TECH, "Phase 2", "Technical\nDesign"),
    (C_DEEP, "Phase 3", "Deep System\nDesign"),
    (C_META, "Phase 4", "Library &\nArch Research"),
    (C_TDD,  "Phase 5", "Test-Driven\nStrategy"),
    (C_IMPL, "Phase 6", "Implementation\n+ Agentic Build"),
]
x = 0.28
for color, ph, name in phases:
    r(s, x, 3.75, 2.12, 1.55, CARD2)
    r(s, x, 3.75, 2.12, 0.06, color)
    tx(s, ph, x, 3.88, 2.12, 0.3, sz=9, bold=True, color=color, align=PP_ALIGN.CENTER)
    tx(s, name, x, 4.22, 2.12, 0.85, sz=11, bold=True, color=WHITE, align=PP_ALIGN.CENTER)
    x += 2.15

tx(s, "10+ Prompts · 6 Phases · Agentic sub-agents protect context during implementation — the full picture.",
   1.3, 5.48, 10.5, 0.38, sz=11, italic=True, color=MUTED, align=PP_ALIGN.CENTER)

r(s, 0.07, 7.1, 13.26, 0.04, C_REQ)
tx(s, "Sources: V1 Prompts PDF  ·  DeepSystemDesign.pdf  ·  TestDrivenDevelopment.pdf  ·  development_session.pdf",
   0.3, 7.18, 12.7, 0.28, sz=8, color=MUTED, align=PP_ALIGN.CENTER)


# ══════════════════════════════════════════════════════════════════════════════
# SLIDE 2 — THE METHODOLOGY
# ══════════════════════════════════════════════════════════════════════════════
s = prs.slides.add_slide(BLANK); bg(s)
r(s, 0, 0, 0.07, 7.5, C_REQ)
header_band(s, "The Methodology: Plan First, Build Later",
            "Why we spent 10+ prompts across 5 phases and 0 lines of implementation code before touching an IDE",
            "APPROACH", C_REQ, "02 / 15")

# Principle statement
r(s, 0.2, 1.18, 12.93, 0.9, CARD2)
tx(s,
   "Most developers jump to implementation the moment they have a rough idea. "
   "This session deliberately inverts that instinct — "
   "every prompt was designed to refine intent, not trigger code generation.",
   0.4, 1.25, 12.5, 0.75, sz=13, color=WHITE, wrap=True)

# Flow diagram — 4 boxes with arrows
steps = [
    (C_REQ,  "INTENT",        "State the goal,\nnot the solution"),
    (C_REQ,  "CLARIFY",       "Answer Claude's\nquestions, scope MVP"),
    (C_TECH, "DESIGN REVIEW", "Review tech design\nbefore any code"),
    (C_DEEP, "DEEP DESIGN",   "Stress-test scalability\n& edge cases"),
]
x = 0.35
for i, (color, title, desc) in enumerate(steps):
    r(s, x, 2.25, 2.85, 1.7, CARD)
    r(s, x, 2.25, 2.85, 0.07, color)
    tx(s, f"Step {i+1}", x+0.12, 2.35, 2.6, 0.28, sz=8, bold=True, color=color)
    tx(s, title, x+0.12, 2.65, 2.6, 0.38, sz=14, bold=True, color=WHITE)
    tx(s, desc, x+0.12, 3.1, 2.6, 0.7, sz=10, color=MUTED)
    if i < 3:
        tx(s, "→", x + 2.88, 2.9, 0.3, 0.4, sz=18, bold=True, color=color)
    x += 3.22

# Key principles below
principles = [
    (C_REQ,  "Intent over instruction",
     "Open with what you want to achieve, not how to build it. Claude asks the right questions."),
    (C_TECH, "Persistent context",
     "CLAUDE.md + requirements.md keep future sessions informed — you never repeat yourself."),
    (C_DEEP, "Model as a thinking partner",
     "Flip to Opus 4.6 when depth matters. Use Sonnet for breadth, Opus for architectural scrutiny."),
    (C_META, "Phase gates are intentional",
     "Every phase transition was explicit — a prompt that said 'let's move to X' before doing X."),
]
x = 0.2
for color, title, desc in principles:
    r(s, x, 4.18, 3.1, 1.45, CARD)
    r(s, x, 4.18, 0.06, 1.45, color)
    tx(s, title, x+0.18, 4.28, 2.8, 0.35, sz=10, bold=True, color=color)
    tx(s, desc, x+0.18, 4.65, 2.8, 0.88, sz=9, color=MUTED, wrap=True)
    x += 3.27

r(s, 0.07, 7.1, 13.26, 0.04, C_REQ)
tx(s, "This deck follows the exact session order — each slide is a prompt and its outcome.",
   0.3, 7.18, 12.7, 0.28, sz=8.5, color=MUTED, align=PP_ALIGN.CENTER)


# ══════════════════════════════════════════════════════════════════════════════
# SLIDE 3 — PHASE 1: PROMPT 1 — Initial Intent
# ══════════════════════════════════════════════════════════════════════════════
s = prs.slides.add_slide(BLANK); bg(s)
r(s, 0, 0, 0.07, 7.5, C_REQ)
header_band(s, "Phase 1 — Prompt 1: Start with Intent, Not a Spec",
            "The opening prompt frames the problem space — Claude is asked to ask questions, not build",
            "REQUIREMENTS DISCOVERY", C_REQ, "03 / 15")

# Full prompt
prompt1 = (
    '"Good Morning. I want to get started building a web app for scoring the risk of a stock '
    'portfolio the user submits. Based on the stocks provided by the user with the units he/she '
    'is holding, the app should compute a score assessing various factors like diversity of the '
    'stocks, skewness towards a particular sector or asset class etc. Also by comparing the '
    'user\'s portfolio with most similar industry benchmarks we need to come up with a score '
    'that explains the users how much similar or dissimilar the user\'s portfolio is. '
    'Can you assimilate these initial thoughts and ask me for more questions around the '
    'requirements of the application itself before we begin building it. Once the pilot set of '
    'requirements are clear, lets work on the technical design and then move to implementation."'
)
prompt_card(s, 0.2, 1.18, 7.8, 2.5, prompt1)

# Annotation callouts on the right
callouts = [
    (C_REQ,  "No tech stack specified",
     "Deliberately leaves architecture open — avoids anchoring Claude to the wrong solution."),
    (C_REQ,  "Asks Claude to ask questions",
     "Flips the dynamic: Claude drives discovery. The user responds, not the other way around."),
    (C_TECH, "Sets a 3-phase expectation",
     "Requirements → Tech Design → Implementation — the sequence is declared upfront."),
]
y = 1.18
for color, title, desc in callouts:
    r(s, 8.2, y, 4.93, 0.75, CARD2)
    r(s, 8.2, y, 0.06, 0.75, color)
    tx(s, title, 8.34, y + 0.06, 4.6, 0.28, sz=10, bold=True, color=color)
    tx(s, desc, 8.34, y + 0.35, 4.6, 0.35, sz=9, color=MUTED, wrap=True)
    y += 0.85

# Claude's response summary
response_card(s, 0.2, 3.82, 7.8, 1.65,
    "Claude responded with a structured list of clarifying questions covering:\n"
    "▸  What sub-scores to include (concentration, sector, beta, benchmark similarity…)\n"
    "▸  Which markets and stock types to support\n"
    "▸  Data source preference (live vs static vs open data)\n"
    "▸  Tech stack preferences\n"
    "▸  Session model (stateless vs authenticated)\n"
    "▸  Visualization needs\n\n"
    "→  No code was written. Claude acted as a product analyst.")

teaching_note(s, 0.2, 5.6, 12.93, 1.28,
    "The key technique: end the first prompt with 'ask me questions before building'. "
    "This single instruction transforms Claude from a code generator into a requirements partner. "
    "The more precise the questions Claude asks, the less rework happens later. "
    "You are essentially hiring Claude as a BA before hiring it as an engineer.")

r(s, 0.07, 7.1, 13.26, 0.04, C_REQ)


# ══════════════════════════════════════════════════════════════════════════════
# SLIDE 4 — PHASE 1: PROMPTS 2 & 3 — Iterative Scoping
# ══════════════════════════════════════════════════════════════════════════════
s = prs.slides.add_slide(BLANK); bg(s)
r(s, 0, 0, 0.07, 7.5, C_REQ)
header_band(s, "Phase 1 — Prompts 2 & 3: Iterative Scoping",
            "Two prompts answer all of Claude's questions — each one closes a decision, not opens one",
            "REQUIREMENTS DISCOVERY", C_REQ, "04 / 15")

# Prompt 2 (left)
p2 = (
    '"For the MVP, let\'s keep things minimal. Portfolio input: US + India common stocks. '
    'Manual entry (ticker + units). CSV upload option. Skip purchase price for MVP. '
    'Sub-scores approach for risk. Top 10 benchmarks for US + India. EOD valuations are fine. '
    'For data I want to see if there\'s a quick way to seed from an open source platform. '
    'For tech stack I prefer Java Spring Boot with H2 DB and plain vanilla HTML+JS. '
    'But let\'s talk about it more after we sort the functional stuff."'
)
prompt_card(s, 0.2, 1.18, 6.3, 2.35, p2, label="USER PROMPT #2")

# Decisions made panel
r(s, 6.65, 1.18, 6.48, 2.35, CARD2)
r(s, 6.65, 1.18, 6.48, 0.06, C_REQ)
tx(s, "✓  DECISIONS LOCKED IN PROMPT 2", 6.8, 1.28, 6.2, 0.28, sz=8, bold=True, color=C_REQ)
decisions2 = [
    "Portfolio input: manual + CSV  |  Markets: US + India only",
    "Sub-score model confirmed  |  10 benchmarks",
    "Tech stack: Java / Spring Boot / H2 / Vanilla HTML+JS",
    "Skipped purchase price (complexity vs MVP value trade-off)",
    "EOD data only — no real-time streaming",
    "Data source: open source (Yahoo Finance explored next)",
]
y = 1.58
for d in decisions2:
    tx(s, "▸  " + d, 6.8, y, 6.1, 0.27, sz=9, color=WHITE)
    y += 0.27

# Prompt 3 (left)
p3 = (
    '"Let\'s go with Yahoo Finance REST API — the Maven wrapper fits well. '
    'Skip geographic mix sub-score — retail investors don\'t cross-invest regions. '
    'Tell me more about how you plan to compute the volatility score. '
    'Fine with benchmark choices for MVP. Keep stateless sessions. '
    'And let\'s recommend actions users could take rather than just leaving it to '
    'interpretation. For visualizations: risk gauge dial, sector pie chart, '
    'and benchmark comparison bar chart."'
)
prompt_card(s, 0.2, 3.68, 6.3, 2.35, p3, label="USER PROMPT #3")

# Decisions from prompt 3
r(s, 6.65, 3.68, 6.48, 2.35, CARD2)
r(s, 6.65, 3.68, 6.48, 0.06, C_REQ)
tx(s, "✓  DECISIONS LOCKED IN PROMPT 3", 6.8, 3.78, 6.2, 0.28, sz=8, bold=True, color=C_REQ)
decisions3 = [
    "Data: Yahoo Finance + yahoofinancejava Maven library",
    "Dropped: geographic mix sub-score (out of scope for retail)",
    "Volatility = Σ(weight × beta) — sourced from Yahoo Finance",
    "Session model: stateless (no auth, no persistence)",
    "Recommendations: actionable, not just raw scores",
    "Visuals: gauge dial  |  sector pie  |  benchmark bar chart",
]
y = 4.08
for d in decisions3:
    tx(s, "▸  " + d, 6.8, y, 6.1, 0.27, sz=9, color=WHITE)
    y += 0.27

teaching_note(s, 0.2, 6.18, 12.93, 0.72,
    "Pattern: Each prompt closes a chapter. Notice the user never says 'and also can you write the code for X'. "
    "Prompts 2 and 3 are pure decision-making — all requirements are locked before any design begins. "
    "This is what keeps Claude from making architectural assumptions the user didn't intend.")

r(s, 0.07, 7.1, 13.26, 0.04, C_REQ)


# ══════════════════════════════════════════════════════════════════════════════
# SLIDE 5 — THE PIVOT: Phase transition + CLAUDE.md
# ══════════════════════════════════════════════════════════════════════════════
s = prs.slides.add_slide(BLANK); bg(s)
r(s, 0, 0, 0.07, 7.5, C_TECH)
header_band(s, "The Pivot: Locking Context Before Moving Phases",
            "Prompt 4 — Before switching to tech design, make the session context durable",
            "PHASE TRANSITION", C_TECH, "05 / 15")

# The prompt
p4 = (
    '"Before we move to the technical design, can you summarize the key things about '
    'this project in a claude.md file. Also summarize the functional requirements in a '
    'separate requirements.md file and refer it from the main project level md file. '
    'I want to ensure this is captured in a persistent way in respective files so that '
    'in future sessions I don\'t have to repeat myself. After that we can move to '
    'technical design. Sounds good?"'
)
prompt_card(s, 0.2, 1.18, 7.5, 1.75, p4, label="USER PROMPT #4 — THE PIVOT PROMPT")

# What this created
r(s, 7.9, 1.18, 5.23, 1.75, CARD2)
r(s, 7.9, 1.18, 5.23, 0.06, C_TECH)
tx(s, "✦  WHAT CLAUDE CREATED", 8.05, 1.28, 5.0, 0.28, sz=8, bold=True, color=C_TECH)
tx(s,
    "CLAUDE.md  — Project identity, tech stack, scope boundaries,\n"
    "              design rationale, and what NOT to build\n\n"
    "docs/requirements.md — Full functional spec: sub-scores, benchmarks,\n"
    "              visualizations, data strategy, out-of-scope items",
   8.05, 1.58, 4.95, 1.25, sz=9.5, color=WHITE, wrap=True)

# Why this matters — big visual
r(s, 0.2, 3.1, 12.93, 1.95, CARD)
r(s, 0.2, 3.1, 12.93, 0.07, C_TECH)
tx(s, "WHY THIS STEP CHANGES EVERYTHING", 0.38, 3.2, 12.5, 0.32, sz=10, bold=True, color=C_TECH)

why_points = [
    ("Session Amnesia is Real",
     "Without CLAUDE.md, every new conversation starts cold. The user would re-explain the project every time."),
    ("Scope Boundaries in Writing",
     "'What NOT to do' is as important as what to build. Writing it down prevents scope creep in future prompts."),
    ("Shared Ground Truth",
     "Both human and Claude now refer to the same document. Design decisions in Phase 2 are grounded in Phase 1."),
    ("The Handoff Pattern",
     "Requirements → persistent file → new phase. This is how professional teams hand off between BAs and architects."),
]
x = 0.38
for title, desc in why_points:
    tx(s, title, x, 3.58, 2.95, 0.3, sz=10, bold=True, color=C_TECH)
    tx(s, desc, x, 3.9, 2.95, 0.9, sz=9, color=MUTED, wrap=True)
    x += 3.2

# Annotation: session note from PDF
r(s, 0.2, 5.22, 12.93, 0.9, NOTE_CARD)
r(s, 0.2, 5.22, 12.93, 0.05, C_META)
tx(s, "📝  ANNOTATION FROM SESSION NOTES",
   0.35, 5.3, 5, 0.25, sz=8, bold=True, color=C_META)
tx(s,
    '"Convert the work into logical markdown files at a logical point. '
    'Here we are shifting gears from Requirements phase to Technical Design phase '
    'and hence let\'s take stock of it." — Session note, recorded mid-session',
   0.35, 5.55, 12.5, 0.5, sz=10, italic=True, color=WHITE, wrap=True)

teaching_note(s, 0.2, 6.25, 12.93, 0.73,
    "The instinct to document before moving phases is not natural — most people jump straight ahead. "
    "This single prompt is what makes the entire project hand-off-safe and future-session-safe. "
    "Think of CLAUDE.md as an architectural decision record that Claude reads at the start of every session.")

r(s, 0.07, 7.1, 13.26, 0.04, C_TECH)


# ══════════════════════════════════════════════════════════════════════════════
# SLIDE 6 — PHASE 2: TECH DESIGN (Prompts 5 & 6)
# ══════════════════════════════════════════════════════════════════════════════
s = prs.slides.add_slide(BLANK); bg(s)
r(s, 0, 0, 0.07, 7.5, C_TECH)
header_band(s, "Phase 2 — Technical Design: Review Before You Build",
            "Prompts 5 & 6 — Design is reviewed and refined collaboratively. Still no code.",
            "TECHNICAL DESIGN", C_TECH, "06 / 15")

# Prompt 5
p5 = (
    '"Yes let\'s proceed with the technical design. High level as I mentioned, we will take '
    'Spring Boot + H2 + Simple vanilla HTML/JS ecosystem. Do come up with the technical '
    'design which we will review together before getting to implementation."'
)
prompt_card(s, 0.2, 1.18, 6.3, 1.4, p5, label="USER PROMPT #5")

r(s, 6.65, 1.18, 6.48, 1.4, CARD2)
r(s, 6.65, 1.18, 6.48, 0.06, C_TECH)
tx(s, "✦  WHAT CLAUDE PRODUCED", 6.8, 1.28, 6.2, 0.28, sz=8, bold=True, color=C_TECH)
tx(s,
    "Full technical design: layered architecture (Controller → Service → Repository), "
    "data flow diagram, Yahoo Finance integration approach, H2 schema, API contract, "
    "currency handling, benchmark seeding strategy, risk scoring algorithm design.",
   6.8, 1.58, 6.1, 0.9, sz=9.5, color=WHITE, wrap=True)

# Prompt 6 — the refinement
p6 = (
    '"I think the Currency Handling part of the design is not necessary. '
    'Retail investors don\'t cross-invest across regions. Let\'s go with equal weight '
    'model for all 5 sub-scores — 20 points each. Market cap distribution is fine with '
    'suggested reference. Yes, let\'s have Ticker validation in UX. The seeding idea '
    'for benchmark data seems good. Do we need to consider initial seeding for securities '
    'and stocks as well — let\'s see the pros and cons of seeding that. '
    'Review these points and let\'s discuss more before implementation."'
)
prompt_card(s, 0.2, 2.73, 6.3, 2.2, p6, label="USER PROMPT #6 — DESIGN REFINEMENT")

# Design decisions from prompt 6
r(s, 6.65, 2.73, 6.48, 2.2, CARD2)
r(s, 6.65, 2.73, 6.48, 0.06, C_TECH)
tx(s, "✦  DESIGN DECISIONS REFINED", 6.8, 2.83, 6.2, 0.28, sz=8, bold=True, color=C_TECH)
design_decisions = [
    "Removed: currency handling (out of scope — no cross-region investing)",
    "Scoring model: equal weights — 20 pts per sub-score (simple, transparent)",
    "UX: ticker validation added to catch bad input early",
    "Seeding: benchmark sector vectors seeded at startup (static, H2)",
    "Decision deferred: stock/security seeding — pros/cons reviewed,\n"
    "   decided to fetch live from Yahoo Finance instead",
    "Explicit gate: 'discuss more before implementation' — no jump to code",
]
y = 3.15
for d in design_decisions:
    tx(s, "▸  " + d, 6.8, y, 6.1, 0.38, sz=9, color=WHITE, wrap=True)
    y += 0.38

# The key insight
r(s, 0.2, 5.08, 12.93, 0.72, CARD)
r(s, 0.2, 5.08, 0.07, 0.72, C_TECH)
tx(s,
    "Notice: Prompt 6 ends with 'discuss more before implementation' — the user explicitly holds the gate open. "
    "This is intentional. The design isn't signed off until both sides agree. "
    "Claude is not given permission to code; it is given permission to clarify.",
   0.4, 5.15, 12.5, 0.6, sz=11, color=WHITE, italic=True, wrap=True)

teaching_note(s, 0.2, 5.93, 12.93, 0.97,
    "Prompt 5 is just 2 sentences. That's enough — requirements are already locked in CLAUDE.md. "
    "Prompt 6 does something critical: it pushes back on Claude's design choices (currency handling), "
    "adjusts the model (equal weights), and defers decisions (stock seeding). "
    "This is collaborative architecture, not passive acceptance of whatever Claude generates.")

r(s, 0.07, 7.1, 13.26, 0.04, C_TECH)


# ══════════════════════════════════════════════════════════════════════════════
# SLIDE 7 — PHASE 3: DEEP SYSTEM DESIGN + MODEL SWITCH
# ══════════════════════════════════════════════════════════════════════════════
s = prs.slides.add_slide(BLANK); bg(s)
r(s, 0, 0, 0.07, 7.5, C_DEEP)
header_band(s, "Phase 3 — Deep System Design: Where Opus 4.6 Takes Over",
            "Prompt 7 — Stress-testing scalability and resilience before a single class is written",
            "DEEP SYSTEM DESIGN", C_DEEP, "07 / 15")

# Model switch callout — prominent
r(s, 0.2, 1.18, 12.93, 0.75, CARD2)
r(s, 0.2, 1.18, 12.93, 0.06, C_DEEP)
tx(s,
    "⚡  MODEL SWITCH:  At this point the session notes recommend switching from Claude Sonnet to Claude Opus 4.6 — "
    "Sonnet is great for breadth (requirements, initial design). Opus brings deeper reasoning for architectural trade-offs, "
    "concurrency models, and failure handling. Match the model to the depth of the question.",
   0.38, 1.28, 12.5, 0.55, sz=10, italic=True, color=WHITE, wrap=True)

# Prompt 7
p7 = (
    '"Cool. Now that we have an initial design, I want to get deeper into the system design '
    'aspects before implementation. From a system design perspective, how is the Yahoo Finance '
    'call modelled for the seed benchmark scenario and for real-time stock data fetches? '
    'Let\'s get into more scalability — in situations when a user portfolio contains say more '
    'than 10K stocks, a single-threaded call to Yahoo Finance APIs is really going to be a '
    'bad design and I would prefer a concurrency factor built into the design. Second, let\'s '
    'review the fallback or retry when for a particular ticker Yahoo APIs don\'t return a response. '
    'Prefer a short-waited (few ms) retry, but the system should gracefully ignore the failed '
    'ticker and proceed with the next ones, but while calculating the scores, the skipped ones '
    'should be ignored from the user portfolio but mentioned to the user while reporting. '
    'There are more technical things I want to go deeper on — but let\'s plan and refine '
    'before we move on."'
)
prompt_card(s, 0.2, 2.05, 6.55, 3.0, p7, label="USER PROMPT #7 — DEEP SYSTEM DESIGN")

# What this prompt probes
r(s, 6.95, 2.05, 6.18, 3.0, CARD2)
r(s, 6.95, 2.05, 6.18, 0.06, C_DEEP)
tx(s, "✦  SYSTEM DESIGN AREAS PROBED", 7.1, 2.15, 5.9, 0.28, sz=8, bold=True, color=C_DEEP)

areas = [
    (C_DEEP,  "Concurrency Model",
     "Yahoo Finance calls parallelised via thread pool\n(not single-threaded sequential)"),
    (C_DEEP,  "Retry & Fallback Strategy",
     "Short-wait retry (ms), graceful skip on failure,\ntransparent reporting to user"),
    (C_META,  "Graceful Degradation",
     "Failed tickers excluded from score calc but\nexplicitly surfaced in the UI report"),
    (C_TECH,  "Benchmark vs Live Data Paths",
     "Two distinct fetch strategies: seeded static\nvs per-request live Yahoo Finance calls"),
]
y = 2.48
for color, title, desc in areas:
    r(s, 7.05, y, 5.95, 0.65, CARD)
    r(s, 7.05, y, 0.06, 0.65, color)
    tx(s, title, 7.18, y + 0.05, 5.7, 0.27, sz=10, bold=True, color=color)
    tx(s, desc, 7.18, y + 0.33, 5.7, 0.3, sz=9, color=MUTED, wrap=True)
    y += 0.72

# Session note
r(s, 0.2, 5.18, 12.93, 0.65, NOTE_CARD)
r(s, 0.2, 5.18, 12.93, 0.05, C_META)
tx(s, "📝  FROM SESSION NOTES",
   0.35, 5.25, 4, 0.25, sz=8, bold=True, color=C_META)
tx(s,
    '"Once the initial technical design is ready, flip the model to Opus 4.6 to get deeper '
    'into the system design aspect and review. Suggested for personal account, but helps in '
    'professional setup also." — Session annotation',
   0.35, 5.5, 12.5, 0.28, sz=9.5, italic=True, color=WHITE, wrap=True)

teaching_note(s, 0.2, 5.97, 12.93, 0.95,
    "Prompt 7 contains three distinct system design problems: concurrency, fault tolerance, and user transparency. "
    "Notice it ends with 'plan and refine before we move on' — still not coding. "
    "This is the hallmark of intent-first prompting: even in deep design, the user controls the gate. "
    "By the time implementation begins, every major decision has been reviewed at least once.")

r(s, 0.07, 7.1, 13.26, 0.04, C_DEEP)


# ══════════════════════════════════════════════════════════════════════════════
# SLIDE 8 — KEY TAKEAWAYS
# ══════════════════════════════════════════════════════════════════════════════
s = prs.slides.add_slide(BLANK); bg(s)
r(s, 0, 0, 0.07, 7.5, C_REQ)
header_band(s, "Key Takeaways: The Intent-First Pattern",
            "What this session demonstrates about effective Claude Code collaboration",
            "SUMMARY", C_REQ, "08 / 15")

# Session stats strip
r(s, 0.2, 1.18, 12.93, 0.85, CARD2)
stats = [
    ("7", "Prompts total"),
    ("3", "Phases covered"),
    ("0", "Lines of code\nwritten yet"),
    ("2", "Persistent docs\ncreated (CLAUDE.md\n+ requirements.md)"),
    ("10", "Benchmarks\nscoped"),
    ("5", "Sub-scores\ndefined"),
]
x = 0.5
for num, label in stats:
    tx(s, num, x, 1.22, 1.8, 0.42, sz=28, bold=True, color=C_REQ, align=PP_ALIGN.CENTER)
    tx(s, label, x, 1.62, 1.8, 0.35, sz=8, color=MUTED, align=PP_ALIGN.CENTER)
    x += 2.12

divider(s, 2.1, C_REQ)

# Takeaways grid
takeaways = [
    (C_REQ,  "1. Open with Intent",
     "Your first prompt should describe what you want to achieve, not how to build it. "
     "Invite Claude to ask questions. This one habit eliminates most early-stage rework."),
    (C_TECH, "2. One Phase at a Time",
     "Explicitly signal phase transitions. 'Let's move to technical design' is a prompt, "
     "not an assumption. Claude holds context but needs you to set the pace."),
    (C_DEEP, "3. Gate Before You Build",
     "End every design prompt with 'let's discuss before implementation'. "
     "The cost of an extra review prompt is zero. The cost of rebuilding bad architecture is not."),
    (C_META, "4. Persist Before You Switch",
     "Before moving phases, write it down. CLAUDE.md + requirements.md means your next "
     "session picks up exactly where this one left off — no re-explaining."),
    (C_REQ,  "5. Match Model to Depth",
     "Sonnet for breadth — requirements, initial design, exploration. "
     "Opus for depth — architectural scrutiny, concurrency, failure modes, trade-offs."),
    (C_TECH, "6. Push Back on Claude",
     "Prompt 6 removed currency handling that Claude designed in. You own the design. "
     "Claude proposes — you decide. The best sessions are a dialogue, not a monologue."),
]
x = 0.2
y = 2.22
col = 0
for color, title, desc in takeaways:
    r(s, x, y, 4.17, 1.6, CARD)
    r(s, x, y, 4.17, 0.06, color)
    tx(s, title, x+0.15, y+0.12, 3.9, 0.35, sz=11, bold=True, color=color)
    tx(s, desc, x+0.15, y+0.5, 3.9, 1.0, sz=9.5, color=MUTED, wrap=True)
    col += 1
    if col == 3:
        x = 0.2; y += 1.72; col = 0
    else:
        x += 4.37

r(s, 0.07, 7.1, 13.26, 0.04, C_REQ)
tx(s, "PortfolioPulse — Working Session v1  ·  Claude Code  ·  Sonnet → Opus 4.6",
   0.3, 7.18, 12.7, 0.28, sz=8.5, color=MUTED, align=PP_ALIGN.CENTER)


# ══════════════════════════════════════════════════════════════════════════════
# SLIDE 9 — PHASE 3B: YAHOO FINANCE LIBRARY INVESTIGATION
# ══════════════════════════════════════════════════════════════════════════════
C_TDD = RGBColor(0x00, 0xD4, 0xFF)   # cyan — TDD phase

s = prs.slides.add_slide(BLANK); bg(s)
r(s, 0, 0, 0.07, 7.5, C_META)
header_band(s, "Phase 3B — Research Before You Commit: The Library Investigation",
            "Prompted Claude to audit the Yahoo Finance dependency before writing a single import statement",
            "DEEP SYSTEM DESIGN", C_META, "09 / 15")

# The prompt
p_lib = (
    '"Fine with 200ms for retry wait time. And 40s is acceptable but let\'s show the progress '
    'feedback so the user knows the system is running behind. The next thing I want to go deeper '
    'on is really the Yahoo Finance API — what kind of rate limiters are set at the API level, '
    'so that we don\'t hit into a rate limiting problem. Can you find more about that? '
    'And separately — is the yahoofinancejava Maven library an asset or a liability for us? '
    'Let\'s evaluate before we commit to it."'
)
prompt_card(s, 0.2, 1.18, 6.1, 1.85, p_lib, label="USER PROMPT — LIBRARY AUDIT")

# What Claude found — right side
r(s, 6.5, 1.18, 6.63, 1.85, CARD2)
r(s, 6.5, 1.18, 6.63, 0.06, C_META)
tx(s, "✦  WHAT CLAUDE FOUND", 6.65, 1.28, 6.35, 0.28, sz=8, bold=True, color=C_META)
tx(s,
    "Yahoo Finance enforces ~1 req/sec sustained, IP-level throttling, "
    "TLS fingerprinting (JA3/JA4), and crumb-based session auth since Nov 2024. "
    "The yahoofinancejava library: 41+ open issues, broken cookie/crumb auth (Issues #211, "
    "#206, #228), no rate limiting, detectable TLS fingerprint, silent crumb corruption.",
   6.65, 1.58, 6.35, 1.35, sz=9.5, color=WHITE, wrap=True)

# Verdict comparison
r(s, 0.2, 3.18, 6.1, 0.5, RGBColor(0x1A, 0x0A, 0x0A))
r(s, 0.2, 3.18, 6.1, 0.05, C_META)
tx(s, "✗  VERDICT: yahoofinancejava is a liability — deprecated, broken, and detectable",
   0.35, 3.25, 5.8, 0.35, sz=10, bold=True, color=C_META)

r(s, 6.5, 3.18, 6.63, 0.5, RGBColor(0x05, 0x1A, 0x10))
r(s, 6.5, 3.18, 6.63, 0.05, C_REQ)
tx(s, "✓  DECISION: Build a custom thin client with OkHttp",
   6.65, 3.25, 6.35, 0.35, sz=10, bold=True, color=C_REQ)

# The custom client breakdown
r(s, 0.2, 3.82, 12.93, 2.15, CARD)
r(s, 0.2, 3.82, 0.07, 2.15, C_REQ)
tx(s, "CUSTOM YAHOO FINANCE CLIENT — 5 COMPONENTS DESIGNED", 0.38, 3.92, 12.5, 0.3,
   sz=10, bold=True, color=C_REQ)

components = [
    ("YahooFinanceClient",
     "Two-phase fetch: batch quotes (/v7, 50 tickers/call) then\nindividual profiles (/v10). Orchestrates the full flow."),
    ("YahooSessionManager",
     "Cookie + crumb lifecycle. 5-min refresh cycle.\nDetects corrupt crumb ('Too Many Requests' string trap)."),
    ("YahooRateLimiter",
     "Semaphore(1), 1 req/sec + 1–3s random jitter.\nMatches Yahoo's safe sustained rate post-Nov 2024."),
    ("YahooResponseParser",
     "JSON parsing for quote and profile responses.\nIsolated so the parser is swappable independently."),
    ("StockProfileCache",
     "24-hour in-memory cache for sector/beta.\nSector classification doesn't change intraday."),
]
x = 0.38
for title, desc in components:
    r(s, x, 4.28, 2.45, 1.55, CARD2)
    r(s, x, 4.28, 2.45, 0.05, C_REQ)
    tx(s, title, x+0.1, 4.37, 2.3, 0.3, sz=9.5, bold=True, color=C_REQ)
    tx(s, desc, x+0.1, 4.7, 2.3, 0.88, sz=8.5, color=MUTED, wrap=True)
    x += 2.55

teaching_note(s, 0.2, 6.1, 12.93, 0.83,
    "Critical pattern: before committing to any third-party library, prompt Claude to audit it — issues count, last commit date, "
    "known bugs, and fit for your use case. The yahoofinancejava library would have caused production failures. "
    "This one research prompt saved a potentially painful mid-implementation pivot. "
    "Claude as a dependency auditor is one of its most underused roles.")

r(s, 0.07, 7.1, 13.26, 0.04, C_META)


# ══════════════════════════════════════════════════════════════════════════════
# SLIDE 10 — ARCHITECTURE LOCK-IN + MERMAID DIAGRAMS
# ══════════════════════════════════════════════════════════════════════════════
s = prs.slides.add_slide(BLANK); bg(s)
r(s, 0, 0, 0.07, 7.5, C_DEEP)
header_band(s, "Architecture Lock-In: Diagrams Before Code",
            "Model switches back to Sonnet — implementation plan produced, architecture visualised. Still no code.",
            "ARCHITECTURE SIGN-OFF", C_DEEP, "10 / 15")

# Model switch strip
r(s, 0.2, 1.18, 12.93, 0.62, CARD2)
r(s, 0.2, 1.18, 12.93, 0.05, C_DEEP)
tx(s,
    "⚡  MODEL SWITCH: Opus 4.6 → Sonnet 4.6  —  Deep design complete. "
    "Switch to Sonnet to summarise, plan, and produce diagrams efficiently. "
    "The user explicitly triggered this: 'Switch the model to Sonnet, summarise me what we\'re going to implement.'",
   0.38, 1.27, 12.5, 0.48, sz=10, italic=False, color=WHITE, wrap=True)

# Implementation plan card
r(s, 0.2, 1.93, 6.35, 3.55, CARD)
r(s, 0.2, 1.93, 0.07, 3.55, C_DEEP)
tx(s, "✦  IMPLEMENTATION PLAN LOCKED", 0.38, 2.03, 6.1, 0.28, sz=9, bold=True, color=C_DEEP)

plan_items = [
    ("Custom Yahoo Client", "YahooFinanceClient · SessionManager · RateLimiter · Parser · Cache"),
    ("Scoring Engine",      "5 independent scorers · HHI · Shannon Entropy · Beta-weighted · Cosine similarity"),
    ("API Endpoints",       "POST /analyze (async) · SSE /progress · GET /result · GET /validate-ticker"),
    ("Data Layer",          "H2: benchmarks + sector_weights · BenchmarkDataSeeder from static JSON"),
    ("Resilience",          "200ms retry · 5s on 429 · session refresh on 401 · graceful skip + renormalize"),
    ("Frontend",            "Single page · SSE progress bar · Chart.js gauge/pie/bar · Sub-score cards"),
    ("Portfolio cap",       "100 stocks MVP · ~3.5 min worst-case · acceptable with progress feedback"),
]
y = 2.38
for title, detail in plan_items:
    r(s, 0.35, y, 6.0, 0.06, C_DEEP)
    tx(s, title, 0.35, y + 0.1, 2.1, 0.28, sz=9.5, bold=True, color=C_DEEP)
    tx(s, detail, 2.5, y + 0.1, 3.9, 0.28, sz=9, color=MUTED, wrap=True)
    y += 0.46

# Architecture diagrams card
r(s, 6.75, 1.93, 6.38, 3.55, CARD)
r(s, 6.75, 1.93, 0.07, 3.55, C_TECH)
tx(s, "✦  3 MERMAID ARCHITECTURE DIAGRAMS PRODUCED", 6.93, 2.03, 6.1, 0.28, sz=9, bold=True, color=C_TECH)

diagrams = [
    (C_TECH, "Full System Architecture",
     "All components + connections: Browser → Controller → Service → "
     "Scoring Engine → Custom Yahoo Client → H2. Colour-coded by layer."),
    (C_TECH, "Analyze Request Sequence",
     "End-to-end lifecycle: form submit → async requestId → "
     "SSE progress stream → scoring → result render."),
    (C_META, "Retry & Fallback Flow",
     "Per-ticker: 200 (ok) · 200 partial (sector missing) · 401 (session refresh) "
     "· 429 (5s backoff) · network error (200ms retry) · not-found (graceful skip)."),
]
y = 2.42
for color, title, desc in diagrams:
    r(s, 6.85, y, 6.15, 1.02, CARD2)
    r(s, 6.85, y, 0.06, 1.02, color)
    tx(s, title, 7.0, y + 0.07, 5.85, 0.28, sz=10, bold=True, color=color)
    tx(s, desc, 7.0, y + 0.38, 5.85, 0.58, sz=9, color=MUTED, wrap=True)
    y += 1.12

# The gate
r(s, 0.2, 5.6, 12.93, 0.42, CARD2)
r(s, 0.2, 5.6, 0.07, 0.42, C_REQ)
tx(s,
    '"All three architecture diagrams are in docs/architecture-diagram.md. '
    'Ready to move to implementation whenever you say go."  — Claude',
   0.38, 5.67, 12.5, 0.32, sz=11, italic=True, color=WHITE)

teaching_note(s, 0.2, 6.13, 12.93, 0.83,
    "The phrase 'ready whenever you say go' is the correct posture — Claude waits for the human to open the gate. "
    "The architecture diagrams serve two purposes: they create a shared visual contract, and they surface "
    "misunderstandings before code is written. A 5-minute diagram review is worth hours of refactoring. "
    "Mermaid in markdown means diagrams live next to the code — version-controlled and always current.")

r(s, 0.07, 7.1, 13.26, 0.04, C_DEEP)


# ══════════════════════════════════════════════════════════════════════════════
# SLIDE 11 — PHASE 5: TEST-DRIVEN DEVELOPMENT STRATEGY
# ══════════════════════════════════════════════════════════════════════════════
s = prs.slides.add_slide(BLANK); bg(s)
r(s, 0, 0, 0.07, 7.5, C_TDD)
header_band(s, "Phase 5 — Test-Driven Strategy: Design Tests Before Code",
            "The last planning phase — TDD strategy designed so every implementation prompt has a test gate",
            "TEST-DRIVEN DEVELOPMENT", C_TDD, "11 / 15")

# Full TDD prompt
p_tdd = (
    '"Good. Now before we begin implementation, I want to design the test cases for the system '
    'first. The test cases should guide the code generation and every time a functionality is '
    'implemented I want the respective unit test cases and integration test cases to run to '
    'ensure the functionality works right and as expected. Can you come up with a plan for the '
    'test design strategy that includes unit test cases and integration test cases with affinity '
    'to the tech stack we have chosen? Also during this TDD approach I don\'t want to waste API '
    'calls — I want a strategy to mock the data similar to Yahoo API responses and then continue '
    'with the build. Only when the application is run in local testing mode and I start with the '
    'test profile, I want the actual API calls to happen and not during code generation time. '
    'Come up with a plan and will review and refine it."'
)
prompt_card(s, 0.2, 1.18, 7.2, 2.38, p_tdd, label="USER PROMPT — TDD STRATEGY")

# Three requirements from the prompt — annotated
r(s, 7.6, 1.18, 5.53, 2.38, CARD2)
r(s, 7.6, 1.18, 5.53, 0.06, C_TDD)
tx(s, "THREE REQUIREMENTS IN ONE PROMPT", 7.75, 1.28, 5.25, 0.28, sz=8, bold=True, color=C_TDD)

tdd_reqs = [
    (C_TDD,  "Tests guide code generation",
     "Not tests-after. Each implementation prompt is paired with its test. "
     "Claude writes the test contract, then the implementation to pass it."),
    (C_META, "No real API calls during build",
     "All Yahoo Finance calls mocked during code generation. "
     "Prevents burning API quota and rate limits on every compile cycle."),
    (C_REQ,  "Test profile for real integration",
     "A Spring Boot 'test' profile activates actual Yahoo Finance calls — "
     "used only for local integration validation, not CI code generation."),
]
y = 1.58
for color, title, desc in tdd_reqs:
    r(s, 7.7, y, 5.3, 0.62, CARD)
    r(s, 7.7, y, 0.06, 0.62, color)
    tx(s, title, 7.85, y + 0.06, 5.05, 0.25, sz=10, bold=True, color=color)
    tx(s, desc, 7.85, y + 0.33, 5.05, 0.28, sz=8.5, color=MUTED, wrap=True)
    y += 0.72

# TDD strategy breakdown
r(s, 0.2, 3.7, 12.93, 2.5, CARD)
r(s, 0.2, 3.7, 12.93, 0.06, C_TDD)
tx(s, "TDD STRATEGY STRUCTURE — DESIGNED BEFORE FIRST IMPLEMENTATION PROMPT",
   0.38, 3.8, 12.5, 0.28, sz=9, bold=True, color=C_TDD)

tdd_cols = [
    ("Unit Tests\n(JUnit 5 + Mockito)", [
        "Each scorer tested in isolation",
        "ConcentrationRiskScorer: HHI edge cases",
        "VolatilityScorer: null beta fallback",
        "BenchmarkSimilarityScorer: cosine edge cases",
        "YahooResponseParser: malformed JSON",
        "YahooSessionManager: crumb corruption",
    ]),
    ("Integration Tests\n(Spring Boot Test)", [
        "PortfolioController end-to-end",
        "Full analysis pipeline with mock client",
        "SSE progress event sequence",
        "Ticker validation endpoint",
        "BenchmarkDataSeeder on startup",
        "Graceful skip + weight renormalization",
    ]),
    ("Mock Strategy\n(WireMock / @MockBean)", [
        "WireMock stubs for /v7/quote responses",
        "WireMock stubs for /v10/quoteSummary",
        "Canned responses: normal, 429, 401, empty",
        "Spring profile: 'mock' (default dev)",
        "Spring profile: 'integration' (real calls)",
        "No Yahoo Finance dependency in CI",
    ]),
    ("Test-per-Feature Gate\n(The Build Rule)", [
        "No feature merged without its unit test",
        "Implementation prompt always pairs test",
        "Claude writes failing test first, then impl",
        "Green tests = implementation accepted",
        "Skipped ticker scenario explicitly tested",
        "Score output structure contract tested",
    ]),
]
x = 0.35
for title, items in tdd_cols:
    r(s, x, 4.12, 3.08, 1.95, CARD2)
    r(s, x, 4.12, 3.08, 0.05, C_TDD)
    tx(s, title, x+0.1, 4.2, 2.9, 0.42, sz=9, bold=True, color=C_TDD)
    yi = 4.65
    for item in items:
        tx(s, "▸  " + item, x+0.1, yi, 2.85, 0.25, sz=8.2, color=MUTED)
        yi += 0.25
    x += 3.2

teaching_note(s, 0.2, 6.33, 12.93, 0.65,
    "Designing TDD strategy before any implementation is the final gate in intent-first development. "
    "The mock profile insight is particularly important: real API calls during code generation burn quota, slow iteration, "
    "and introduce network flakiness into what should be a deterministic build loop. "
    "TDD here isn't bureaucracy — it's a forcing function that prevents implementation drift from the design.")

r(s, 0.07, 7.1, 13.26, 0.04, C_TDD)


# ══════════════════════════════════════════════════════════════════════════════
# SLIDE 12 — THE FULL ARC: AGENTIC DEVELOPMENT REDEFINED
# ══════════════════════════════════════════════════════════════════════════════
s = prs.slides.add_slide(BLANK); bg(s)
r(s, 0, 0, 0.07, 7.5, C_REQ)
header_band(s, "The Full Arc: What Agentic Development Actually Looks Like",
            "The counter-intuitive truth — more time planning with Claude = faster, cleaner implementation",
            "FULL SUMMARY", C_REQ, "12 / 15")

# Timeline strip — the full journey
r(s, 0.2, 1.18, 12.93, 1.35, CARD2)
r(s, 0.2, 1.18, 12.93, 0.05, C_REQ)
tx(s, "THE COMPLETE PRE-IMPLEMENTATION JOURNEY", 0.38, 1.25, 12.5, 0.28, sz=9, bold=True, color=C_REQ)

phases_timeline = [
    (C_REQ,  "Phase 1\nRequirements\n3 prompts"),
    (C_TECH, "Phase 2\nTech Design\n2 prompts"),
    (C_DEEP, "Phase 3\nDeep System\nDesign"),
    (C_META, "Phase 4\nLibrary &\nArch Research"),
    (C_TDD,  "Phase 5\nTDD\nStrategy"),
    (RGBColor(0x40, 0x40, 0x60), "Phase 6\nImplementation\n← CODE STARTS HERE"),
]
x = 0.35
for i, (color, label) in enumerate(phases_timeline):
    is_code = i == 5
    r(s, x, 1.55, 2.08, 0.85, CARD if not is_code else RGBColor(0x28, 0x28, 0x45))
    r(s, x, 1.55, 0.06, 0.85, color)
    tx(s, label, x+0.12, 1.6, 1.88, 0.75, sz=8.5,
       bold=True if is_code else False, color=color if not is_code else MUTED,
       align=PP_ALIGN.CENTER)
    if i < 5:
        tx(s, "→", x+2.1, 1.88, 0.25, 0.3, sz=14, bold=True, color=color)
    x += 2.2

# Updated session stats
r(s, 0.2, 2.66, 12.93, 0.75, CARD)
stats2 = [
    ("10+", "Prompts before\nfirst impl. prompt"),
    ("5",   "Phases of\nplanning"),
    ("0",   "Lines of impl.\ncode yet written"),
    ("4",   "Persistent docs\n(CLAUDE.md, reqs,\ntech-design, sys-design)"),
    ("3",   "Architecture\ndiagrams\n(Mermaid)"),
    ("100%","Test strategy\ndefined before\nimpl. begins"),
]
x = 0.45
for num, label in stats2:
    tx(s, num, x, 2.69, 2.0, 0.38, sz=22, bold=True, color=C_REQ, align=PP_ALIGN.CENTER)
    tx(s, label, x, 3.05, 2.0, 0.32, sz=7.5, color=MUTED, align=PP_ALIGN.CENTER)
    x += 2.12

# Eight principles
r(s, 0.2, 3.52, 12.93, 0.04, C_REQ)
tx(s, "8 PRINCIPLES OF INTENT-FIRST AGENTIC DEVELOPMENT", 0.2, 3.6, 12.93, 0.28,
   sz=9, bold=True, color=C_REQ, align=PP_ALIGN.CENTER)

principles8 = [
    (C_REQ,  "1. Intent before instructions",
     "First prompt: what you want, not how to build. Invite questions."),
    (C_TECH, "2. Explicit phase gates",
     "Signal every transition. 'Let's move to X' before doing X."),
    (C_DEEP, "3. Depth-matched models",
     "Sonnet for breadth. Opus for architectural depth and trade-offs."),
    (C_META, "4. Persist before switching",
     "CLAUDE.md + docs = no re-explaining across sessions."),
    (C_TDD,  "5. Research before committing",
     "Audit libraries, APIs, and rate limits before any import statement."),
    (C_REQ,  "6. Visualise before coding",
     "Architecture diagrams surface misunderstandings in minutes, not days."),
    (C_TECH, "7. Tests before implementation",
     "TDD strategy designed upfront. Every feature ships with its test."),
    (C_DEEP, "8. Mock early, integrate late",
     "No real API calls during code generation. Test profiles for real integration."),
]
x = 0.2
y = 3.97
col = 0
for color, title, desc in principles8:
    r(s, x, y, 3.1, 0.97, CARD)
    r(s, x, y, 0.06, 0.97, color)
    tx(s, title, x+0.15, y+0.07, 2.85, 0.3, sz=9.5, bold=True, color=color)
    tx(s, desc, x+0.15, y+0.4, 2.85, 0.52, sz=8.5, color=MUTED, wrap=True)
    col += 1
    if col == 4:
        x = 0.2; y += 1.05; col = 0
    else:
        x += 3.28

r(s, 0.07, 7.1, 13.26, 0.04, C_REQ)
tx(s,
    "PortfolioPulse — Full Working Session  ·  Claude Code  ·  Sonnet ⇄ Opus 4.6  ·  "
    "Sources: V1 Prompts PDF · DeepSystemDesign.pdf · TestDrivenDevelopment.pdf",
   0.3, 7.18, 12.7, 0.28, sz=8, color=MUTED, align=PP_ALIGN.CENTER)


# ══════════════════════════════════════════════════════════════════════════════
# SLIDE 13 — PHASE 6: THE IMPLEMENTATION KICKOFF
# ══════════════════════════════════════════════════════════════════════════════
C_IMPL = RGBColor(0x4A, 0xDE, 0x80)   # green

s = prs.slides.add_slide(BLANK); bg(s)
r(s, 0, 0, 0.07, 7.5, C_IMPL)
header_band(s, "Phase 6 — The Kickoff: Planning Ends, Building Begins",
            "After 5 phases and 10+ prompts of pure planning, a single decision opens the gate to implementation",
            "IMPLEMENTATION KICKOFF", C_IMPL, "13 / 15")

# The transition moment — centre stage
r(s, 0.2, 1.18, 12.93, 0.72, CARD2)
r(s, 0.2, 1.18, 12.93, 0.06, C_IMPL)
tx(s,
    "The session notes record: \"Kick off the code generation after all the stages of deep planning.\" "
    "No elaborate prompt needed. The planning phases did the work. The implementation prompt is a gate open, not a specification.",
   0.38, 1.28, 12.5, 0.55, sz=12, color=WHITE, wrap=True)

# Three deliberate decisions made at kickoff
r(s, 0.2, 2.05, 12.93, 0.32, CARD)
tx(s, "THREE DELIBERATE DECISIONS MADE BEFORE THE FIRST LINE OF CODE",
   0.35, 2.1, 12.5, 0.25, sz=9, bold=True, color=C_IMPL)

decisions = [
    (C_IMPL, "Model Selection",
     "Ideally Opus 4.6 for code generation depth",
     "Used Sonnet 4.6 to conserve daily token budget",
     '"Ideally I would switch the model to Opus 4.6 while\nthe code gen kicks in, to save tokens for the day I didn\'t"'),
    (C_TDD,  "Context Management",
     "Did NOT clear the session context",
     "50% token space still available — stays useful for code review",
     '"I did not clear the session as my context still has\n50% token space. Context is still a productive workspace."'),
    (C_META, "Skills Disabled",
     "No Claude Code skills activated",
     "Every skill consumes context — preserved for code discussion",
     '"I have not enabled any skills so far as I want my\ncontext for code discussion."'),
]
x = 0.2
for color, title, good, reason, quote in decisions:
    r(s, x, 2.48, 4.27, 3.45, CARD)
    r(s, x, 2.48, 0.07, 3.45, color)
    tx(s, title, x+0.15, 2.58, 3.98, 0.32, sz=12, bold=True, color=color)
    r(s, x+0.15, 3.0, 3.95, 0.04, color)
    tx(s, "IDEAL →", x+0.15, 3.08, 1.1, 0.25, sz=8, bold=True, color=C_IMPL)
    tx(s, good, x+1.28, 3.08, 2.85, 0.25, sz=9, color=WHITE)
    tx(s, "ACTUAL →", x+0.15, 3.38, 1.1, 0.25, sz=8, bold=True, color=C_META)
    tx(s, reason, x+1.28, 3.38, 2.85, 0.25, sz=9, color=WHITE)
    r(s, x+0.15, 3.7, 3.95, 0.04, RGBColor(0x30, 0x40, 0x55))
    tx(s, quote, x+0.15, 3.78, 3.98, 0.95, sz=8.5, italic=True, color=MUTED, wrap=True)
    x += 4.37

teaching_note(s, 0.2, 6.08, 12.93, 0.88,
    "The kickoff moment reveals that context is a finite, managed resource — not an infinite scratch pad. "
    "Every decision (model choice, context clear vs retain, skills on/off) is a context budget call. "
    "This is what separates experienced Claude Code users from beginners: "
    "beginners start a new session for everything. Experts know when to preserve, when to clear, and what each costs.")

r(s, 0.07, 7.1, 13.26, 0.04, C_IMPL)
tx(s, "Source: development_session.pdf — session annotations at implementation kickoff",
   0.3, 7.18, 12.7, 0.28, sz=8, color=MUTED, align=PP_ALIGN.CENTER)


# ══════════════════════════════════════════════════════════════════════════════
# SLIDE 14 — THE AGENTIC CONTEXT PROTECTION MODEL
# ══════════════════════════════════════════════════════════════════════════════
s = prs.slides.add_slide(BLANK); bg(s)
r(s, 0, 0, 0.07, 7.5, C_IMPL)
header_band(s, "The Agentic Model: Claude Protects Its Own Context",
            "The most important insight of the session — Claude autonomously delegates to sub-agents. The user never asked.",
            "AGENTIC CONTEXT PROTECTION", C_IMPL, "14 / 15")

# THE KEY QUOTE — front and centre
r(s, 0.2, 1.18, 12.93, 0.88, RGBColor(0x05, 0x22, 0x12))
r(s, 0.2, 1.18, 12.93, 0.07, C_IMPL)
tx(s, "📌  DIRECT SESSION ANNOTATION — VERBATIM", 0.38, 1.28, 9, 0.25, sz=8, bold=True, color=C_IMPL)
tx(s, "\"Claude handles the code development to sub-agents to protect the context — "
       "important point to note — I did not have to say that.\"",
   0.38, 1.52, 12.5, 0.48, sz=15, bold=True, italic=True, color=WHITE, wrap=True)

# The model diagram — centre of slide
# Main conversation box
r(s, 0.2, 2.22, 3.8, 3.2, CARD2)
r(s, 0.2, 2.22, 3.8, 0.07, C_TDD)
tx(s, "MAIN CONVERSATION\n(User ↔ Claude)", 0.3, 2.33, 3.6, 0.45, sz=10, bold=True,
   color=C_TDD, align=PP_ALIGN.CENTER)
main_items = [
    "Architecture decisions",
    "Design review & refinement",
    "Test result interpretation",
    "Scope & priority calls",
    "Error diagnosis",
    "Context: PRESERVED",
]
y = 2.85
for item in main_items:
    col = C_IMPL if "PRESERVED" in item else MUTED
    bold = "PRESERVED" in item
    tx(s, ("✓  " if "PRESERVED" in item else "▸  ") + item,
       0.35, y, 3.45, 0.28, sz=9.5, color=col, bold=bold)
    y += 0.34

# Arrow right
tx(s, "delegates\ncode tasks\n→", 4.1, 3.3, 1.1, 0.7, sz=10, bold=True,
   color=C_IMPL, align=PP_ALIGN.CENTER)
tx(s, "results\nreturned\n←", 4.1, 4.1, 1.1, 0.7, sz=10, bold=True,
   color=C_IMPL, align=PP_ALIGN.CENTER)

# Sub-agent box
r(s, 5.3, 2.22, 3.8, 3.2, CARD2)
r(s, 5.3, 2.22, 3.8, 0.07, C_META)
tx(s, "SUB-AGENT\n(Fresh Context Window)", 5.4, 2.33, 3.6, 0.45, sz=10, bold=True,
   color=C_META, align=PP_ALIGN.CENTER)
sub_items = [
    "Code generation (full files)",
    "Test implementation",
    "Refactoring tasks",
    "File writes & edits",
    "Own full token budget",
    "Context: ISOLATED",
]
y = 2.85
for item in sub_items:
    col = C_META if "ISOLATED" in item else MUTED
    bold = "ISOLATED" in item
    tx(s, ("⚡  " if "ISOLATED" in item else "▸  ") + item,
       5.45, y, 3.5, 0.28, sz=9.5, color=col, bold=bold)
    y += 0.34

# Why this matters — right panel
r(s, 9.3, 2.22, 3.83, 3.2, CARD)
r(s, 9.3, 2.22, 3.83, 0.07, C_IMPL)
tx(s, "WHY THIS MATTERS", 9.45, 2.32, 3.55, 0.3, sz=10, bold=True, color=C_IMPL)

why_items = [
    ("Generates without clogging",
     "Code gen is verbose. Sub-agent output doesn't fill the main context window."),
    ("Full budget for complex tasks",
     "Sub-agent starts with 100% tokens — can handle large file generation cleanly."),
    ("Main context stays sharp",
     "You keep discussing architecture without scrolling past 800 lines of generated code."),
    ("Autonomous orchestration",
     "Claude decides when to delegate. You don't manage the sub-agent lifecycle."),
]
y = 2.68
for title, desc in why_items:
    tx(s, "▸  " + title, 9.45, y, 3.55, 0.27, sz=9.5, bold=True, color=C_IMPL)
    tx(s, "   " + desc, 9.45, y + 0.27, 3.55, 0.32, sz=8.5, color=MUTED, wrap=True)
    y += 0.72

# Auto-compaction strip
r(s, 0.2, 5.57, 12.93, 0.42, CARD2)
r(s, 0.2, 5.57, 0.07, 0.42, C_TDD)
tx(s, "⚡  AUTO-COMPACTION  —  When the main context fills up during a long implementation session, "
       "Claude Code automatically compacts the conversation history to reclaim token space. "
       "Session note: \"Notice the auto compaction of the conversation to get back the context memory.\"",
   0.35, 5.63, 12.5, 0.32, sz=9.5, color=WHITE, wrap=True)

teaching_note(s, 0.2, 6.1, 12.93, 0.88,
    "The sub-agent model is the single most important agentic behaviour to understand. "
    "It means Claude Code is not just a chat interface with file access — it is an orchestrator. "
    "The main conversation is the control plane. Sub-agents are the execution plane. "
    "Claude routes work between them autonomously. Your job is to stay on the control plane: "
    "review, decide, steer. Let the sub-agents generate, write, and test.")

r(s, 0.07, 7.1, 13.26, 0.04, C_IMPL)
tx(s, "Source: development_session.pdf — \"Claude handles the code development to sub agents to protect the context\"",
   0.3, 7.18, 12.7, 0.28, sz=8, color=MUTED, align=PP_ALIGN.CENTER)


# ══════════════════════════════════════════════════════════════════════════════
# SLIDE 15 — THE FULL TERMINAL LOOP + COMPLETE ARC
# ══════════════════════════════════════════════════════════════════════════════
s = prs.slides.add_slide(BLANK); bg(s)
r(s, 0, 0, 0.07, 7.5, C_IMPL)
header_band(s, "The Terminal as a Complete Development Environment",
            "Git, commits, memory, context — everything managed from within Claude Code without leaving the terminal",
            "DEVELOPMENT LOOP", C_IMPL, "15 / 15")

# Three "never left the terminal" moments
moments = [
    (C_IMPL, "git add + commit",
     "Initial Git Commit",
     '"Do an initial commit — I should have done it already. But this is to show that '
     'you can do everything from within the Claude Code terminal without leaving it."',
     [
         "Staged files from Claude Code prompt",
         "Commit message authored by Claude",
         "git push executed in-session",
         "No IDE or terminal tab switch needed",
     ]),
    (C_TDD,  "profile memory",
     "Memory Persisted to Profile",
     '"Got it added to Claude personal profile memory."',
     [
         "Key project decisions written to memory",
         "Survives session end and context clear",
         "Auto-loaded in future sessions",
         "No manual note-taking needed",
     ]),
    (C_META, "auto-compaction",
     "Token Pressure → Plan Pivot",
     '"While the implementation is happening I\'m losing out on tokens, so taking a '
     'detour — and change of plan as below."',
     [
         "Recognised token pressure mid-session",
         "Auto-compaction triggered by Claude Code",
         "Deliberate scope pivot to stay productive",
         "Adapted plan without losing context",
     ]),
]
x = 0.2
for color, icon, title, quote, items in moments:
    r(s, x, 1.18, 4.27, 4.62, CARD)
    r(s, x, 1.18, 0.07, 4.62, color)
    r(s, x+0.12, 1.28, 4.02, 0.28, CARD2)
    tx(s, icon, x+0.22, 1.3, 3.9, 0.24, sz=8, bold=True, color=color)
    tx(s, title, x+0.15, 1.62, 3.95, 0.35, sz=13, bold=True, color=color)
    r(s, x+0.15, 2.05, 3.9, 0.04, RGBColor(0x30, 0x40, 0x55))
    tx(s, quote, x+0.15, 2.13, 3.95, 1.05,
       sz=9, italic=True, color=MUTED, wrap=True)
    r(s, x+0.15, 3.25, 3.9, 0.04, RGBColor(0x30, 0x40, 0x55))
    yi = 3.35
    for item in items:
        tx(s, "▸  " + item, x+0.18, yi, 3.8, 0.28, sz=9.5, color=WHITE)
        yi += 0.32
    x += 4.37

# GitHub confirmation
r(s, 0.2, 5.93, 12.93, 0.5, RGBColor(0x05, 0x22, 0x12))
r(s, 0.2, 5.93, 12.93, 0.06, C_IMPL)
tx(s, "🚀  BASE COMMIT LIVE:", 0.35, 6.01, 2.5, 0.33, sz=10, bold=True, color=C_IMPL)
tx(s, "github.com/muthujothi/portfoliopulse",
   2.88, 6.01, 5, 0.33, sz=11, bold=True, color=WHITE)
tx(s, "— confirmed from within the Claude Code terminal session",
   7.9, 6.06, 5.0, 0.28, sz=9, italic=True, color=MUTED)

teaching_note(s, 0.2, 6.55, 12.93, 0.45,
    "The full loop: intent → plan → design → test strategy → code generation (via sub-agents) → commit → memory → repeat. "
    "Every step happened inside Claude Code. The terminal is not a tool you visit. It is the environment you live in.")

r(s, 0.07, 7.1, 13.26, 0.04, C_IMPL)
tx(s, "PortfolioPulse — Complete Working Session  ·  6 Phases  ·  Claude Code + Agentic Sub-Agents  ·  github.com/muthujothi/portfoliopulse",
   0.3, 7.18, 12.7, 0.28, sz=8, color=MUTED, align=PP_ALIGN.CENTER)


# ── Save ─────────────────────────────────────────────────────────────────────
out = "/Users/muthuchithambarajothi/Documents/personal_apps/portfoliopulse/docs/PortfolioPulse_SessionDeck.pptx"
prs.save(out)
print("Saved →", out)
