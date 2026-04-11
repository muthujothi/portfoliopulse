# PortfolioPulse — Portfolio Risk Analyser

PortfolioPulse scores the risk of a stock portfolio across five dimensions and gives retail investors clear, actionable recommendations — no sign-up, no cost, no data stored.

Enter your holdings (ticker + units), click **Analyse Portfolio**, and get back a full risk breakdown in under a minute.

---

## Portfolio Input

Enter stock tickers and units directly in the form. Tickers are validated against Yahoo Finance in real time as you type — green checkmark means the ticker is recognised. Indian tickers without the `.NS` suffix are auto-corrected.

![Portfolio input form with live ticker validation](docs/screenshots/input-form.png)

**Supported markets:** US stocks (NYSE / NASDAQ) and India NSE stocks (`.NS` suffix).
**No login required** — nothing is stored or sent anywhere beyond Yahoo Finance API calls.

---

## Overall Risk Score & Sub-scores

After analysis, the app shows a gauge dial with your composite risk score (0–100, higher = lower risk) and five sub-score cards with specific, actionable recommendations.

![Overall risk score gauge and sub-score breakdown](docs/screenshots/output-risk-score.png)

| Sub-score | What it measures |
|---|---|
| **Concentration Risk** | Over-indexing on a single stock (HHI on portfolio weights) |
| **Sector Diversity** | Spread across GICS sectors |
| **Market Cap Mix** | Balance of Large / Mid / Small cap vs a 60/30/10 target |
| **Volatility** | Weighted-average portfolio beta *(coming soon)* |
| **Benchmark Match** | Cosine similarity vs 10 major benchmarks *(coming soon)* |

Score labels: **Low Risk** (≥ 80) · **Moderate Risk** (≥ 60) · **Elevated Risk** (≥ 40) · **High Risk** (< 40)

---

## Sector Allocation & Market-Cap Distribution

Two charts show how your portfolio is distributed across sectors and market-cap categories, with your cap mix compared against an ideal 60 / 30 / 10 (Large / Mid / Small) benchmark.

![Sector allocation pie chart and market-cap distribution bar chart](docs/screenshots/output-charts.png)

---

## Holdings Breakdown

A full table shows every holding enriched with live data — company name, sector, cap category, current price, portfolio value, weight, and beta. A `*` next to beta means a sector-average fallback was used (Yahoo Finance returned no beta for that ticker).

![Holdings table with enriched live market data](docs/screenshots/output-holdings.png)

---

## What it does

| Feature | Details |
|---|---|
| **Portfolio input** | Manual row entry — US tickers (e.g. `AAPL`) or India NSE tickers (e.g. `RELIANCE.NS`). Auto-corrects Indian tickers missing the `.NS` suffix. |
| **Live validation** | Tickers are validated against Yahoo Finance as you type. |
| **5 sub-scores** | Concentration Risk, Sector Diversification, Market Cap Distribution, Volatility, Benchmark Similarity — each 0–100, equally weighted. |
| **Overall risk score** | Composite 0–100 score with a gauge dial and risk label. |
| **Recommendations** | Specific, actionable recommendation per sub-score — not just numbers. |
| **3 charts** | Risk gauge dial, Sector allocation pie, Market-cap distribution bar chart. |
| **Holdings table** | Full breakdown: company name, sector, cap category, live price, value, portfolio weight, beta. |
| **No login required** | Stateless — nothing is stored or sent anywhere beyond Yahoo Finance API calls. |

---

## Benchmarks supported

6 US indices — S&P 500, NASDAQ 100, DJIA, Russell 2000, S&P 500 Growth, S&P 500 Value
4 India indices — Nifty 50, Sensex, Nifty Next 50, Nifty Midcap 100

---

## Tech stack

| Layer | Technology |
|---|---|
| Backend | Java 17+, Spring Boot 3, Spring MVC |
| Database | H2 (in-memory) — benchmark seed data only |
| Frontend | Plain HTML + Vanilla JavaScript, Chart.js |
| Market data | Yahoo Finance REST API via custom OkHttp client |
| Build | Maven |

The custom OkHttp client handles cookie/crumb session management and rate limiting (1 req/sec with jitter) to stay within Yahoo Finance's sustained rate limits.

---

## Running locally

**Prerequisites:** Java 17+, Maven 3.8+

```bash
git clone <repo-url>
cd portfoliopulse
mvn spring-boot:run
```

Open **http://localhost:8080** in your browser.

The first analysis after startup takes a few extra seconds while a Yahoo Finance session is established. Subsequent analyses benefit from a 24-hour in-memory profile cache (sector + beta per ticker).

### Running tests

```bash
# Unit + integration tests (no real API calls — WireMock stubs)
mvn test

# Live integration tests (real Yahoo Finance API)
mvn test -Plive-integration
```

---

## How to use

1. Enter ticker symbols and units for each holding.
   - US stocks: `AAPL`, `MSFT`, `NVDA`
   - India NSE stocks: `RELIANCE.NS`, `INFY.NS` (or just `RELIANCE` — auto-corrected)
2. Click **Analyse Portfolio**.
3. A real-time progress bar shows the fetch and scoring phases.
4. Results appear with your overall score, sub-score cards, charts, and holdings table.
5. Click **← Analyse Another Portfolio** to start over.

**Limits:** Up to 100 holdings per analysis. All-US or all-India only — mixed-market portfolios are not supported. Stocks only (no ETFs, crypto, bonds).

---

## Architecture highlights

- **Async analysis pipeline** — POST `/api/portfolio/analyze` returns a `requestId` immediately. Analysis runs in a background thread pool. Progress is streamed to the browser via **Server-Sent Events (SSE)**.
- **Two-phase data fetch** — Phase 1 batches quote data (up to 50 tickers per call). Phase 2 fetches sector + beta profiles individually with rate limiting and a 24-hour cache.
- **Graceful degradation** — tickers that fail to fetch are excluded from scoring, weights are renormalised, and the user is warned.
- **Stateless** — no user sessions, no database writes at runtime. Results held in a 10-minute in-memory cache keyed by `requestId`.

---

## Project structure

```
src/
  main/
    java/com/curiousminds/portfoliopulse/
      client/yahoo/        # Yahoo Finance OkHttp client, session + rate limiter
      config/              # Async executor, OkHttp config
      controller/          # REST endpoints (/analyze, /progress, /result, /validate-ticker)
      model/               # Domain objects, request/response DTOs
      service/             # Analysis pipeline, scoring engine, progress tracker, result cache
      service/scoring/     # 5 scorer implementations
    resources/
      static/              # index.html, app.js, styles.css
      data/                # Benchmark seed JSON
  test/                    # Unit + integration tests (WireMock)
docs/
  requirements.md
  technical-design.md
  system-design-deep-dive.md
  screenshots/             # UI screenshots used in this README
```

---

## Limitations (MVP scope)

- No user authentication or portfolio persistence
- No purchase price / cost basis / P&L tracking
- No real-time price streaming (end-of-day only)
- US and India markets only; no crypto, ETFs, bonds, or mutual funds
- No mixed-market portfolios (all-US or all-India only)
- Volatility and Benchmark Similarity sub-scores show placeholder scores pending full implementation
