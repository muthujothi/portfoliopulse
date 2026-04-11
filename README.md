# PortfolioPulse — Portfolio Risk Analyser

PortfolioPulse scores the risk of a stock portfolio across five dimensions and gives retail investors clear, actionable recommendations — no sign-up, no cost, no data stored.

Enter your holdings (ticker + units), click **Analyse Portfolio**, and get back a full risk breakdown in under a minute.

---

## What it does

| Feature | Details |
|---|---|
| **Portfolio input** | Manual row entry — US tickers (e.g. `AAPL`) or India NSE tickers (e.g. `RELIANCE.NS`). Auto-corrects Indian tickers missing the `.NS` suffix. |
| **Live validation** | Tickers are validated against Yahoo Finance as you type. |
| **5 sub-scores** | Concentration Risk, Sector Diversification, Market Cap Distribution, Volatility (beta-weighted), Benchmark Similarity — each 0–100, equally weighted. |
| **Overall risk score** | Composite 0–100 score with a gauge dial and risk label (Low / Moderate / Elevated / High Risk). |
| **Recommendations** | Specific, actionable recommendation per sub-score — not just numbers. |
| **3 charts** | Risk gauge dial, Sector allocation pie, Market-cap distribution bar chart. |
| **Holdings table** | Full breakdown: company name, sector, cap category, live price, value, portfolio weight, beta. |
| **No login required** | Stateless — nothing is stored or sent anywhere beyond Yahoo Finance API calls. |

---

## Screenshots

**Input — portfolio entry with live ticker validation**

> Add US or India tickers, enter units, and click Analyse Portfolio. Tickers are validated in real time.

**Output — risk score and holdings breakdown (India portfolio example)**

| Ticker | Company | Sector | Cap | Price | Units | Value | Weight | Beta |
|---|---|---|---|---|---|---|---|---|
| RELIANCE.NS | Reliance Industries Ltd | Energy | Large | 1,350.20 | 100 | INR 1,35,020 | 31.1% | 0.22 |
| BHARTIARTL.NS | Bharti Airtel Limited | Communication Services | Large | 1,870.00 | 75 | INR 1,40,250 | 32.3% | 0.02 |
| INFY.NS | Infosys Limited | Technology | Large | 1,292.50 | 60 | INR 77,550 | 17.8% | 0.20 |
| ICICIBANK.NS | ICICI Bank Ltd | Financial Services | Large | 1,321.90 | 25 | INR 33,047 | 7.6% | 0.29 |
| HDFCBANK.NS | HDFC Bank Ltd | Financial Services | Large | 810.30 | 30 | INR 24,309 | 5.6% | 0.49 |
| ITC.NS | ITC Ltd | Consumer Defensive | Large | 304.25 | 80 | INR 24,340 | 5.6% | -0.13 |

---

## Risk scoring model

Each sub-score is 0–100 (higher = lower risk / better diversification). The five sub-scores are averaged equally to produce the **Overall Risk Score**.

| Sub-score | What it measures | Method |
|---|---|---|
| **Concentration Risk** | Over-indexing on a single stock | Herfindahl-Hirschman Index (HHI) on portfolio weights |
| **Sector Diversification** | Spread across GICS sectors | Entropy / sector weight distribution |
| **Market Cap Distribution** | Balance of Large / Mid / Small cap | Deviation from a target 60/30/10 mix |
| **Volatility** | Portfolio beta vs market | Weighted-average beta across holdings |
| **Benchmark Similarity** | How closely the portfolio matches a major index | Cosine similarity of sector weight vectors vs 10 benchmarks |

### Benchmarks supported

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

**No external dependencies for market data beyond Yahoo Finance.** The custom OkHttp client handles cookie/crumb session management and rate limiting (1 req/sec with jitter) to stay within Yahoo Finance's sustained rate limits.

---

## Running locally

**Prerequisites:** Java 17+, Maven 3.8+

```bash
# Clone and run
git clone <repo-url>
cd portfoliopulse
mvn spring-boot:run
```

Open **http://localhost:8080** in your browser.

The first analysis after startup will take a few extra seconds as a Yahoo Finance session is established. Subsequent analyses benefit from a 24-hour in-memory profile cache (sector + beta data per ticker).

### Running tests

```bash
# Unit + integration tests (no real API calls — WireMock stubs)
mvn test

# Live integration tests (real Yahoo Finance API)
mvn test -Plive-integration
```

---

## How to use

1. Enter ticker symbols and number of units for each holding.
   - US stocks: `AAPL`, `MSFT`, `NVDA`
   - India NSE stocks: `RELIANCE.NS`, `INFY.NS`, `HDFCBANK.NS` (or just `RELIANCE` — auto-corrected)
2. Click **Analyse Portfolio**.
3. A real-time progress bar shows fetch and scoring phases.
4. Results appear with your overall risk score, sub-score cards, charts, and a full holdings table.
5. Click **← Analyse Another Portfolio** to start over.

### Supported inputs

- Up to **100 holdings** per analysis
- US and India tickers only — mixed-market portfolios are not supported
- Stocks only — no ETFs, crypto, mutual funds, or bonds in MVP

---

## Architecture highlights

- **Async analysis pipeline** — POST `/api/portfolio/analyze` returns a `requestId` immediately. Analysis runs in a background thread pool. Progress is streamed to the browser via **Server-Sent Events (SSE)**.
- **Two-phase data fetch** — Phase 1 batches quote data (up to 50 tickers per call). Phase 2 fetches sector + beta profiles individually with rate limiting and a 24-hour cache.
- **Graceful degradation** — tickers that fail to fetch are excluded from scoring, weights are renormalised, and the user is warned.
- **Stateless** — no user sessions, no database writes at runtime. Results are held in a 10-minute in-memory cache keyed by `requestId`.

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
```

---

## Limitations (MVP scope)

- No user authentication or portfolio persistence
- No purchase price / cost basis / P&L tracking
- No real-time price streaming (end-of-day only)
- US and India markets only; no crypto, ETFs, bonds, or mutual funds
- No mixed-market portfolios (all-US or all-India only)
- Volatility and Benchmark Similarity sub-scores show placeholder scores pending full implementation
