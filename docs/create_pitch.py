from pptx import Presentation
from pptx.util import Inches, Pt, Emu
from pptx.dml.color import RGBColor
from pptx.enum.text import PP_ALIGN
from pptx.util import Inches, Pt
import math

# ── Color palette ─────────────────────────────────────────────────────────────
DARK_BG      = RGBColor(0x0D, 0x1B, 0x2A)   # deep navy
CARD_BG      = RGBColor(0x14, 0x2A, 0x42)   # slightly lighter navy
ACCENT_TEAL  = RGBColor(0x00, 0xC9, 0xA7)   # vivid teal (CTA / highlight)
ACCENT_AMBER = RGBColor(0xFF, 0xB7, 0x00)   # amber (warning / sub-score)
ACCENT_RED   = RGBColor(0xFF, 0x4D, 0x4D)   # risk red
TEXT_WHITE   = RGBColor(0xFF, 0xFF, 0xFF)
TEXT_MUTED   = RGBColor(0xA0, 0xB4, 0xC8)
RULE_COLOR   = RGBColor(0x00, 0xC9, 0xA7)

prs = Presentation()
prs.slide_width  = Inches(13.33)
prs.slide_height = Inches(7.5)

BLANK_LAYOUT = prs.slide_layouts[6]   # completely blank

# ══════════════════════════════════════════════════════════════════════════════
# Helper utilities
# ══════════════════════════════════════════════════════════════════════════════

def add_rect(slide, left, top, width, height, fill_color, transparency=0):
    shape = slide.shapes.add_shape(
        1, Inches(left), Inches(top), Inches(width), Inches(height)
    )
    shape.line.fill.background()
    shape.fill.solid()
    shape.fill.fore_color.rgb = fill_color
    return shape


def add_text(slide, text, left, top, width, height,
             font_size=16, bold=False, color=TEXT_WHITE,
             align=PP_ALIGN.LEFT, italic=False, wrap=True):
    txb = slide.shapes.add_textbox(
        Inches(left), Inches(top), Inches(width), Inches(height)
    )
    tf = txb.text_frame
    tf.word_wrap = wrap
    p = tf.paragraphs[0]
    p.alignment = align
    run = p.add_run()
    run.text = text
    run.font.size = Pt(font_size)
    run.font.bold = bold
    run.font.italic = italic
    run.font.color.rgb = color
    run.font.name = "Calibri"
    return txb


def add_line(slide, x1, y1, x2, y2, color=RULE_COLOR, width_pt=1.5):
    from pptx.util import Pt as PtU
    connector = slide.shapes.add_connector(
        1,
        Inches(x1), Inches(y1),
        Inches(x2), Inches(y2)
    )
    connector.line.color.rgb = color
    connector.line.width = Pt(width_pt)


def pill_card(slide, left, top, w, h, bg, title, title_color,
              body_lines, body_color=TEXT_WHITE, icon=""):
    add_rect(slide, left, top, w, h, bg)
    # icon + title row
    txt = (icon + "  " + title) if icon else title
    add_text(slide, txt, left + 0.15, top + 0.1, w - 0.2, 0.4,
             font_size=12, bold=True, color=title_color)
    y = top + 0.5
    for line in body_lines:
        add_text(slide, line, left + 0.15, y, w - 0.25, 0.28,
                 font_size=9.5, color=body_color)
        y += 0.27


# ══════════════════════════════════════════════════════════════════════════════
# SLIDE 1 — THE PITCH
# ══════════════════════════════════════════════════════════════════════════════
s1 = prs.slides.add_slide(BLANK_LAYOUT)

# Full background
add_rect(s1, 0, 0, 13.33, 7.5, DARK_BG)

# Left accent bar
add_rect(s1, 0, 0, 0.07, 7.5, ACCENT_TEAL)

# ── TOP HEADER BAND ──────────────────────────────────────────────────────────
add_rect(s1, 0.07, 0, 13.26, 1.35, CARD_BG)

add_text(s1, "PORTFOLIOPULSE", 0.35, 0.08, 6, 0.55,
         font_size=34, bold=True, color=ACCENT_TEAL)
add_text(s1, "Know Your Risk. Own Your Returns.", 0.37, 0.65, 7, 0.45,
         font_size=16, italic=True, color=TEXT_MUTED)

# Slide label top-right
add_text(s1, "01 / PITCH", 11.1, 0.1, 2, 0.35,
         font_size=10, bold=True, color=ACCENT_TEAL, align=PP_ALIGN.RIGHT)

# ── DIVIDER ──────────────────────────────────────────────────────────────────
add_rect(s1, 0.07, 1.35, 13.26, 0.04, ACCENT_TEAL)

# ── PROBLEM NARRATIVE (left ~55%) ────────────────────────────────────────────
add_text(s1, "The Problem Every Retail Investor Faces", 0.35, 1.55, 7.8, 0.55,
         font_size=22, bold=True, color=TEXT_WHITE)

# Narrative block
add_rect(s1, 0.2, 2.18, 8.1, 1.9, CARD_BG)
add_rect(s1, 0.2, 2.18, 0.07, 1.9, ACCENT_AMBER)

narrative = (
    "Most investors can tell you exactly what they own — but very few can tell you "
    "how risky it actually is.\n\n"
    "They may be unknowingly over-concentrated in one stock or sector, exposed to "
    "high market volatility, or holding a portfolio that looks diversified on the surface "
    "but behaves like a single bet. Without a structured way to measure this, risk remains "
    "invisible — until it isn't."
)
add_text(s1, narrative, 0.45, 2.28, 7.7, 1.72,
         font_size=11.5, color=TEXT_WHITE, wrap=True)

# ── USP COLUMN (right ~40%) ──────────────────────────────────────────────────
add_rect(s1, 8.5, 1.4, 4.7, 5.5, CARD_BG)
add_rect(s1, 8.5, 1.4, 4.7, 0.06, ACCENT_TEAL)

add_text(s1, "What PortfolioPulse Does", 8.65, 1.55, 4.35, 0.45,
         font_size=14, bold=True, color=ACCENT_TEAL)

usps = [
    ("◆", ACCENT_TEAL, "Instant Risk Intelligence",
     "Enter tickers → get a risk score in seconds.\nNo finance degree required."),
    ("◆", ACCENT_AMBER, "5-Dimensional Risk Analysis",
     "Concentration · Sector · Market-Cap\nVolatility · Benchmark Similarity"),
    ("◆", ACCENT_TEAL, "US + India Markets",
     "NYSE / NASDAQ tickers and NSE tickers\n(.NS suffix) — both in one portfolio."),
    ("◆", ACCENT_AMBER, "Actionable Recommendations",
     "Not just scores — specific advice\nto reduce your actual risk exposure."),
    ("◆", ACCENT_TEAL, "Compare to 10 Benchmarks",
     "S&P 500, NASDAQ 100, Nifty 50, Sensex\n& 6 more — see where you really stand."),
]
y = 2.05
for icon, ic, title, body in usps:
    add_text(s1, icon, 8.65, y, 0.35, 0.3, font_size=11, bold=True, color=ic)
    add_text(s1, title, 9.05, y, 4.0, 0.28, font_size=11, bold=True, color=TEXT_WHITE)
    add_text(s1, body, 9.05, y + 0.27, 4.0, 0.4, font_size=9, color=TEXT_MUTED)
    y += 0.8

# ── BOTTOM: Solution hook (full width minus right panel) ─────────────────────
add_rect(s1, 0.07, 4.1, 8.3, 2.7, CARD_BG)
add_rect(s1, 0.07, 4.1, 0.06, 2.7, ACCENT_TEAL)

add_text(s1, "The Solution", 0.35, 4.2, 4, 0.4,
         font_size=13, bold=True, color=ACCENT_TEAL)
add_text(s1,
         "PortfolioPulse is a zero-login, instant portfolio risk scorer for everyday investors.\n"
         "Enter your US or Indian stock holdings — manually or via CSV — and receive a\n"
         "comprehensive, score-driven risk report with charts and next-step recommendations.\n"
         "No financial jargon. No subscription. No data stored.",
         0.35, 4.62, 7.85, 1.8,
         font_size=11.5, color=TEXT_WHITE)

# Target audience tag
add_rect(s1, 0.35, 6.45, 2.4, 0.38, ACCENT_TEAL)
add_text(s1, "  TARGET: Retail Investors", 0.35, 6.46, 2.4, 0.35,
         font_size=10, bold=True, color=DARK_BG)

add_rect(s1, 2.9, 6.45, 2.0, 0.38, ACCENT_AMBER)
add_text(s1, "  US + India Markets", 2.9, 6.46, 2.0, 0.35,
         font_size=10, bold=True, color=DARK_BG)

add_rect(s1, 5.05, 6.45, 2.0, 0.38, CARD_BG)
add_text(s1, "  Zero Login Required", 5.05, 6.46, 2.0, 0.35,
         font_size=10, bold=False, color=ACCENT_TEAL)

# Footer line
add_rect(s1, 0.07, 7.2, 13.26, 0.03, ACCENT_TEAL)
add_text(s1, "Powered by Yahoo Finance live data  ·  Built with Java / Spring Boot  ·  MVP 2026",
         0.35, 7.25, 12, 0.28, font_size=8.5, color=TEXT_MUTED)


# ══════════════════════════════════════════════════════════════════════════════
# SLIDE 2 — WHAT WE'RE BUILDING
# ══════════════════════════════════════════════════════════════════════════════
s2 = prs.slides.add_slide(BLANK_LAYOUT)

add_rect(s2, 0, 0, 13.33, 7.5, DARK_BG)
add_rect(s2, 0, 0, 0.07, 7.5, ACCENT_AMBER)

# Header band
add_rect(s2, 0.07, 0, 13.26, 1.1, CARD_BG)
add_text(s2, "WHAT WE'RE BUILDING", 0.35, 0.1, 8, 0.5,
         font_size=28, bold=True, color=ACCENT_AMBER)
add_text(s2, "Feature Breakdown — PortfolioPulse MVP", 0.37, 0.63, 8, 0.38,
         font_size=13, italic=True, color=TEXT_MUTED)
add_text(s2, "02 / FEATURES", 11.0, 0.1, 2.2, 0.35,
         font_size=10, bold=True, color=ACCENT_AMBER, align=PP_ALIGN.RIGHT)

add_rect(s2, 0.07, 1.1, 13.26, 0.04, ACCENT_AMBER)

# ── ROW 1: INPUT + RISK ENGINE (two wide cards) ───────────────────────────────
# Card A: Portfolio Input
add_rect(s2, 0.2, 1.22, 4.0, 2.65, CARD_BG)
add_rect(s2, 0.2, 1.22, 4.0, 0.07, ACCENT_TEAL)
add_text(s2, "📋  Portfolio Input", 0.38, 1.32, 3.6, 0.42,
         font_size=13, bold=True, color=ACCENT_TEAL)

input_items = [
    "Manual entry: stock ticker + units held",
    "CSV upload for bulk import",
    "US stocks: standard tickers (AAPL, MSFT)",
    "India stocks: NSE tickers with .NS suffix",
    "          (RELIANCE.NS, TCS.NS)",
    "Live EOD prices via Yahoo Finance API",
    "No purchase price required (MVP)",
]
y = 1.8
for item in input_items:
    add_text(s2, ("▸  " if not item.startswith(" ") else "") + item.strip(),
             0.42, y, 3.7, 0.27, font_size=9.5, color=TEXT_WHITE)
    y += 0.27

# Card B: Risk Engine
add_rect(s2, 4.4, 1.22, 4.6, 2.65, CARD_BG)
add_rect(s2, 4.4, 1.22, 4.6, 0.07, ACCENT_RED)
add_text(s2, "⚙️  5-Dimension Risk Engine", 4.58, 1.32, 4.2, 0.42,
         font_size=13, bold=True, color=ACCENT_RED)

scores = [
    (ACCENT_RED,   "Concentration Risk",      "HHI on portfolio weight distribution"),
    (ACCENT_AMBER, "Sector Diversification",  "Spread across GICS sectors (Tech/Finance/…)"),
    (ACCENT_TEAL,  "Market Cap Distribution", "Balance of Large / Mid / Small cap"),
    (ACCENT_RED,   "Volatility (Beta)",       "Σ(weight × beta) — from Yahoo Finance"),
    (ACCENT_AMBER, "Benchmark Similarity",    "Cosine similarity vs 10 benchmarks"),
]
y = 1.82
for color, title, desc in scores:
    add_rect(s2, 4.5, y, 0.12, 0.22, color)
    add_text(s2, title, 4.7, y - 0.01, 2.5, 0.25,
             font_size=10, bold=True, color=TEXT_WHITE)
    add_text(s2, desc, 4.7, y + 0.22, 4.15, 0.22,
             font_size=8.5, color=TEXT_MUTED)
    y += 0.5

# Card C: Benchmarks (right side, spanning two rows)
add_rect(s2, 9.2, 1.22, 3.95, 5.65, CARD_BG)
add_rect(s2, 9.2, 1.22, 3.95, 0.07, ACCENT_AMBER)
add_text(s2, "📊  10 Reference Benchmarks", 9.35, 1.32, 3.6, 0.42,
         font_size=13, bold=True, color=ACCENT_AMBER)

add_text(s2, "🇺🇸  US Markets", 9.38, 1.85, 3.5, 0.32,
         font_size=10, bold=True, color=ACCENT_TEAL)
us_bench = [
    "S&P 500 (^GSPC / SPY)",
    "NASDAQ 100 (^NDX / QQQ)",
    "Dow Jones Industrial (^DJI)",
    "Russell 2000 (^RUT / IWM)",
    "S&P 500 Growth (IVW)",
    "S&P 500 Value (IVE)",
]
y = 2.2
for b in us_bench:
    add_text(s2, "▸  " + b, 9.42, y, 3.6, 0.27, font_size=9.5, color=TEXT_WHITE)
    y += 0.27

add_text(s2, "🇮🇳  India Markets", 9.38, y + 0.1, 3.5, 0.32,
         font_size=10, bold=True, color=ACCENT_TEAL)
y += 0.45
india_bench = [
    "Nifty 50 (^NSEI)",
    "Sensex (^BSESN)",
    "Nifty Next 50 (^NSMIDCP)",
    "Nifty Midcap 100",
]
for b in india_bench:
    add_text(s2, "▸  " + b, 9.42, y, 3.6, 0.27, font_size=9.5, color=TEXT_WHITE)
    y += 0.27

add_rect(s2, 9.3, y + 0.1, 3.7, 0.04, ACCENT_AMBER)
add_text(s2, "Sector vectors seeded in H2 at startup.\nCosine similarity picks your closest match.",
         9.35, y + 0.2, 3.65, 0.55, font_size=9, italic=True, color=TEXT_MUTED)

# ── ROW 2: Recommendations + Visualizations ───────────────────────────────────
# Card D: Recommendations
add_rect(s2, 0.2, 4.05, 4.0, 2.2, CARD_BG)
add_rect(s2, 0.2, 4.05, 4.0, 0.07, ACCENT_TEAL)
add_text(s2, "💡  Actionable Recommendations", 0.38, 4.15, 3.7, 0.42,
         font_size=13, bold=True, color=ACCENT_TEAL)

recs = [
    '"Your portfolio is 62% in Technology.\n  Add Healthcare or Financials."',
    '"Beta 1.8 — very aggressive.\n  Consider defensive stocks."',
    '"AAPL = 45% of portfolio.\n  Diversify to reduce concentration."',
]
y = 4.65
for rec in recs:
    add_rect(s2, 0.35, y, 3.7, 0.7, DARK_BG)
    add_text(s2, rec, 0.48, y + 0.06, 3.55, 0.62, font_size=9,
             italic=True, color=ACCENT_AMBER)
    y += 0.77

# Card E: Visualizations
add_rect(s2, 4.4, 4.05, 4.6, 2.2, CARD_BG)
add_rect(s2, 4.4, 4.05, 4.6, 0.07, ACCENT_RED)
add_text(s2, "📈  3 Core Visualizations", 4.58, 4.15, 4.2, 0.42,
         font_size=13, bold=True, color=ACCENT_RED)

viz = [
    ("Risk Gauge Dial",
     "Needle-style 0–100 dial showing\noverall portfolio risk level"),
    ("Sector Pie Chart",
     "Portfolio value breakdown\nby GICS sector"),
    ("Benchmark Bar Chart",
     "Side-by-side sector allocation:\nyour portfolio vs closest benchmark"),
]
y = 4.62
for title, desc in viz:
    add_text(s2, "▸  " + title, 4.58, y, 4.35, 0.28,
             font_size=10, bold=True, color=TEXT_WHITE)
    add_text(s2, "   " + desc, 4.58, y + 0.27, 4.35, 0.35,
             font_size=9, color=TEXT_MUTED)
    y += 0.68

# Footer
add_rect(s2, 0.07, 7.18, 13.26, 0.03, ACCENT_AMBER)
add_text(s2, "Tech Stack: Java 17 · Spring Boot · H2 (in-memory) · Yahoo Finance API · Vanilla HTML/JS · Maven",
         0.35, 7.23, 12, 0.28, font_size=8.5, color=TEXT_MUTED)

# ── Save ─────────────────────────────────────────────────────────────────────
out = "/Users/muthuchithambarajothi/Documents/personal_apps/portfoliopulse/docs/PortfolioPulse_Pitch.pptx"
prs.save(out)
print("Saved →", out)
