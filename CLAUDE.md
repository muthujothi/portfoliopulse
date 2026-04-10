# PortfolioPulse — Project Context for Claude

## What is this project?

**PortfolioPulse** is a web application that scores the risk of a user's stock portfolio. The user provides their holdings (stock tickers + units), and the app computes a multi-dimensional risk score, compares the portfolio against industry benchmarks, and provides actionable recommendations.

Target users: **retail investors** (non-professional) investing in US and/or India stock markets.

## Functional Requirements

See [`docs/requirements.md`](docs/requirements.md) for the full functional specification.

Key highlights:
- Manual entry + CSV upload for portfolio input
- 5 sub-scores: Concentration Risk, Sector Diversification, Market Cap Distribution, Volatility (beta-weighted), Benchmark Similarity
- 10 benchmarks: 6 US (S&P 500, NASDAQ 100, DJIA, Russell 2000, S&P 500 Growth/Value) + 4 India (Nifty 50, Sensex, Nifty Next 50, Nifty Midcap 100)
- Actionable recommendations per sub-score
- 3 visualizations: risk gauge dial, sector pie chart, benchmark comparison bar chart
- Stateless sessions — no login, no persistence

## Tech Stack

| Layer | Technology |
|---|---|
| Backend | Java 17+, Spring Boot — base package: `com.curiousminds.portfoliopulse` |
| Database | H2 (in-memory, for MVP) |
| Frontend | Plain Vanilla HTML + JavaScript (no framework) |
| Market Data | Yahoo Finance REST API via **custom thin client** (OkHttp) |
| Build | Maven |

**Important:** Do NOT use the `yahoofinancejava` Maven library (`sstrickx/yahoofinance-api`). It is broken/unmaintained (41+ open issues, broken auth since 2023). We use a custom OkHttp-based client with proper cookie/crumb management.

## Technical Design

See [`docs/technical-design.md`](docs/technical-design.md) for the full technical specification.
See [`docs/system-design-deep-dive.md`](docs/system-design-deep-dive.md) for concurrency, rate limiting, and retry design.

## Data Strategy

- **Stock data** (price, sector, market cap, beta): fetched live from Yahoo Finance via custom thin client
- **Benchmark compositions**: seeded into H2 at app startup from static JSON
- US stocks: standard tickers (e.g., `AAPL`, `MSFT`)
- India stocks: NSE tickers with `.NS` suffix (e.g., `RELIANCE.NS`, `TCS.NS`)
- Single-market portfolios only — no mixing US + India tickers (auto-detected)
- EOD data only — no real-time streaming in MVP

## Key Design Decisions & Rationale

- **Custom Yahoo Finance client over library**: yahoofinancejava is broken; custom OkHttp client with session/crumb management is reliable
- **1 req/sec rate limit + jitter**: Yahoo Finance throttles aggressively since Nov 2024; this is the safe sustained rate
- **Two-phase fetch**: Phase 1 batches quotes (50 tickers/call), Phase 2 fetches profiles individually (sector, beta)
- **24-hour in-memory profile cache**: sector/beta are stable; caching avoids redundant API calls
- **SSE progress feedback**: long-running analyses show real-time progress to the user
- **Async request model**: POST returns requestId immediately; result fetched after COMPLETE SSE event
- **No mixed-market portfolios**: avoids currency conversion complexity; auto-detected from ticker suffixes
- **Equal sub-score weights**: 20% each for all 5 sub-scores
- **Portfolio cap: 100 stocks for MVP**: ~3.5 min worst case; acceptable with progress bar
- **Graceful degradation**: failed tickers excluded from scoring, weights renormalized, reported to user
- **MarketDataProvider interface**: enables swapping Yahoo Finance for a paid provider post-MVP

## Project Status

- [x] Requirements finalized
- [x] Technical design
- [ ] Implementation

## Test Strategy

- **Unit tests** (`@Tag("unit")`) — pure Java, no Spring, run via `mvn test`
- **Integration tests** (`@Tag("integration")`) — Spring context + WireMock stubs, run via `mvn test`
- **Live tests** (`@Tag("live-integration")`) — real Yahoo Finance API, run via `mvn test -Plive-integration` only
- `app.yahoo.base-url` overridden to WireMock in `application-test.properties` — real API calls are structurally impossible during `mvn test`
- JS frontend tested manually (no Jest for MVP)
- Coverage tracked informally (no Jacoco build gate)
- WireMock dependency: `org.wiremock:wiremock-standalone:3.3.1` (test scope only)

## What NOT to do (MVP scope boundaries)

- Do not add user auth / login / session persistence
- Do not support crypto, ETFs, mutual funds, or bonds
- Do not support markets outside US and India
- Do not add real-time price streaming
- Do not add purchase price / cost basis / P&L tracking
- Do not add portfolio simulation or what-if analysis
