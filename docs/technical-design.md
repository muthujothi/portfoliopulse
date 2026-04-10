# PortfolioPulse — Technical Design (MVP)

**Revision 2 — Updated 2026-04-10**
Changes from Rev 1: Custom Yahoo Finance client (replaces yahoofinancejava library),
currency handling removed, market auto-detection added, equal sub-score weights,
progress feedback via SSE, portfolio cap at 5000 stocks.

---

## 1. Architecture Overview

```
┌─────────────────────────────────────────────────────────────┐
│                        BROWSER                              │
│                                                             │
│  ┌─────────────────────────────────────────────────────┐   │
│  │              index.html + app.js                    │   │
│  │  ┌──────────────┐  ┌──────────┐  ┌──────────────┐  │   │
│  │  │ Portfolio    │  │  Charts  │  │Sub-score     │  │   │
│  │  │ Input Form   │  │(Chart.js)│  │Cards + Recs  │  │   │
│  │  └──────────────┘  └──────────┘  └──────────────┘  │   │
│  └──────────────────────┬──────────────────────────────┘   │
│                         │ REST (JSON) + SSE (progress)     │
└─────────────────────────┼──────────────────────────────────┘
                          │
                          ▼
┌─────────────────────────────────────────────────────────────┐
│                    SPRING BOOT APP                          │
│                                                             │
│  ┌──────────────────┐      ┌─────────────────────────────┐ │
│  │PortfolioController│      │      Scoring Engine         │ │
│  │  POST /analyze   │      │  ┌───────────────────────┐  │ │
│  │  GET  /validate  │      │  │ConcentrationRiskScorer│  │ │
│  │  GET  /progress  │      │  │SectorDiversification  │  │ │
│  └───────┬──────────┘      │  │MarketCapScorer        │  │ │
│          │                 │  │VolatilityScorer       │  │ │
│  ┌───────▼──────────┐     │  │BenchmarkSimilarity    │  │ │
│  │PortfolioAnalysis │────►│  └───────────────────────┘  │ │
│  │    Service       │     └─────────────────────────────┘ │
│  └───────┬──────────┘                                      │
│          │                                                  │
│  ┌───────▼───────────────────────────────────────────┐     │
│  │          MarketDataProvider (interface)            │     │
│  │                    │                              │     │
│  │    ┌───────────────▼──────────────────┐           │     │
│  │    │    YahooFinanceClient             │           │     │
│  │    │    (Custom thin client using      │           │     │
│  │    │     OkHttp + cookie/crumb mgmt)  │           │     │
│  │    └───────────────┬──────────────────┘           │     │
│  └────────────────────┼──────────────────────────────┘     │
│                       │                                     │
│  ┌────────────────────┼──────────────────────────────┐     │
│  │        H2 Database │                              │     │
│  │  benchmarks        │  benchmark_sector_weights    │     │
│  └────────────────────┼──────────────────────────────┘     │
└───────────────────────┼─────────────────────────────────────┘
                        │ HTTPS
                        ▼
              Yahoo Finance REST API
         query1.finance.yahoo.com/v7/...
         query1.finance.yahoo.com/v10/...
```

**Request flow:**
1. User submits holdings (ticker + units) via form or CSV upload
2. Frontend validates: all tickers must be same market (auto-detected: `.NS` = India, else = US)
3. Frontend POSTs to `/api/portfolio/analyze`
4. Backend fetches stock data from Yahoo Finance via custom thin client (concurrent, rate-limited)
5. Frontend subscribes to `/api/portfolio/progress/{requestId}` (SSE) for real-time progress
6. Scoring engine computes 5 sub-scores (equal weight: 20% each) using fetched data + H2 benchmark data
7. Response returned with scores, chart data, recommendations, and any skipped tickers
8. Frontend renders gauge, pie chart, bar chart, and sub-score cards

---

## 2. Project Structure

```
portfoliopulse/
├── pom.xml
├── CLAUDE.md
├── docs/
│   ├── requirements.md
│   ├── technical-design.md          # this file
│   └── system-design-deep-dive.md
├── src/
│   ├── main/
│   │   ├── java/com/portfoliopulse/
│   │   │   ├── PortfolioPulseApplication.java
│   │   │   │
│   │   │   ├── controller/
│   │   │   │   └── PortfolioController.java          # REST + SSE endpoints
│   │   │   │
│   │   │   ├── service/
│   │   │   │   ├── PortfolioAnalysisService.java     # Orchestrator
│   │   │   │   └── scoring/
│   │   │   │       ├── ScoreResult.java              # score + label + recommendation
│   │   │   │       ├── ConcentrationRiskScorer.java
│   │   │   │       ├── SectorDiversificationScorer.java
│   │   │   │       ├── MarketCapScorer.java
│   │   │   │       ├── VolatilityScorer.java
│   │   │   │       └── BenchmarkSimilarityScorer.java
│   │   │   │
│   │   │   ├── client/
│   │   │   │   ├── MarketDataProvider.java            # Interface
│   │   │   │   └── yahoo/
│   │   │   │       ├── YahooFinanceClient.java        # Custom thin client
│   │   │   │       ├── YahooSessionManager.java       # Cookie + crumb lifecycle
│   │   │   │       ├── YahooResponseParser.java       # JSON → domain objects
│   │   │   │       └── YahooRateLimiter.java          # Semaphore + jitter
│   │   │   │
│   │   │   ├── model/
│   │   │   │   ├── request/
│   │   │   │   │   ├── PortfolioRequest.java         # { holdings: [{ticker, units}] }
│   │   │   │   │   └── HoldingRequest.java
│   │   │   │   ├── response/
│   │   │   │   │   ├── PortfolioAnalysisResponse.java
│   │   │   │   │   └── ProgressEvent.java            # SSE event payload
│   │   │   │   └── domain/
│   │   │   │       ├── EnrichedHolding.java          # Holding + fetched data
│   │   │   │       ├── SkippedHolding.java           # Failed ticker + reason
│   │   │   │       ├── FetchResult.java              # enriched + skipped lists
│   │   │   │       └── SectorWeight.java
│   │   │   │
│   │   │   ├── entity/
│   │   │   │   ├── Benchmark.java
│   │   │   │   └── BenchmarkSectorWeight.java
│   │   │   │
│   │   │   ├── repository/
│   │   │   │   ├── BenchmarkRepository.java
│   │   │   │   └── BenchmarkSectorWeightRepository.java
│   │   │   │
│   │   │   └── config/
│   │   │       ├── AsyncConfig.java                  # Thread pool bean
│   │   │       └── BenchmarkDataSeeder.java          # Seeds H2 via CommandLineRunner
│   │   │
│   │   └── resources/
│   │       ├── application.properties
│   │       ├── data/
│   │       │   └── benchmark-compositions.json
│   │       └── static/
│   │           ├── index.html
│   │           ├── app.js
│   │           └── styles.css
│   │
│   └── test/
│       └── java/com/portfoliopulse/
│           ├── client/yahoo/                         # Yahoo client unit tests
│           └── scoring/                              # Scorer unit tests
```

---

## 3. H2 Data Model

```sql
CREATE TABLE benchmarks (
    id      BIGINT AUTO_INCREMENT PRIMARY KEY,
    name    VARCHAR(100) NOT NULL,   -- "S&P 500"
    ticker  VARCHAR(50),             -- "^GSPC"
    market  VARCHAR(5) NOT NULL      -- "US" or "IN"
);

CREATE TABLE benchmark_sector_weights (
    id              BIGINT AUTO_INCREMENT PRIMARY KEY,
    benchmark_id    BIGINT NOT NULL REFERENCES benchmarks(id),
    sector          VARCHAR(100) NOT NULL,  -- GICS sector name
    weight          DECIMAL(6,4) NOT NULL   -- e.g., 0.2850 = 28.5%
);
```

**Sectors (GICS standard, 11 sectors):**
`Technology`, `Healthcare`, `Financials`, `Consumer Discretionary`, `Consumer Staples`,
`Energy`, `Industrials`, `Materials`, `Real Estate`, `Utilities`, `Communication Services`

Seeded at startup from `benchmark-compositions.json` via `BenchmarkDataSeeder`.

---

## 4. API Contract

### 4.1 `POST /api/portfolio/analyze`

Accepts portfolio, triggers async analysis, returns a request ID for progress tracking.

**Request:**
```json
{
  "holdings": [
    { "ticker": "AAPL", "units": 10 },
    { "ticker": "MSFT", "units": 25 },
    { "ticker": "GOOG", "units": 8  }
  ]
}
```

**Validation rules (return 400 if violated):**
- At least 1 holding required
- Max 5000 holdings
- All tickers must be same market (auto-detected: `.NS`/`.BO` suffix = India, else = US)
- Units must be > 0
- No duplicate tickers

**Response:**
```json
{
  "requestId": "a1b2c3d4",
  "totalValue": 18450.00,
  "currency": "USD",
  "overallScore": 68,
  "overallLabel": "Moderate Risk",

  "holdings": [
    {
      "ticker": "AAPL",
      "companyName": "Apple Inc.",
      "sector": "Technology",
      "marketCapCategory": "Large",
      "price": 175.50,
      "value": 1755.00,
      "weight": 0.095,
      "beta": 1.24,
      "betaIsFallback": false
    }
  ],

  "skippedHoldings": [
    {
      "ticker": "BADTICKER",
      "units": 20,
      "reason": "Ticker not found on Yahoo Finance"
    }
  ],

  "warnings": [
    "1 of 4 holdings could not be resolved and was excluded from scoring.",
    "Scores are based on 3 holdings representing the resolvable portion of your portfolio."
  ],

  "subScores": {
    "concentrationRisk": {
      "score": 72,
      "label": "Moderate",
      "recommendation": "Your top holding (AAPL) represents 38% of your portfolio. Consider capping individual stocks at 20%."
    },
    "sectorDiversification": {
      "score": 55,
      "label": "Low",
      "recommendation": "62% of your portfolio is in Technology. Adding Healthcare or Financials could improve balance."
    },
    "marketCapDistribution": {
      "score": 80,
      "label": "Good",
      "recommendation": "Well-balanced across market cap sizes with healthy large-cap stability."
    },
    "volatility": {
      "score": 45,
      "label": "Aggressive",
      "portfolioBeta": 1.42,
      "recommendation": "Portfolio beta of 1.42 means 42% more volatile than the market. Consider defensive stocks."
    },
    "benchmarkSimilarity": {
      "score": 81,
      "label": "High",
      "closestBenchmark": "NASDAQ 100",
      "similarityPct": 81,
      "recommendation": "Your portfolio closely resembles the NASDAQ 100. If unintentional, broaden sector exposure."
    }
  },

  "sectorAllocation": [
    { "sector": "Technology",  "weight": 0.62, "value": 11439.00 },
    { "sector": "Financials",  "weight": 0.21, "value": 3874.50  },
    { "sector": "Energy",      "weight": 0.17, "value": 3136.50  }
  ],

  "benchmarkComparison": {
    "benchmarkName": "NASDAQ 100",
    "userSectorWeights": {
      "Technology": 0.62, "Financials": 0.21, "Energy": 0.17
    },
    "benchmarkSectorWeights": {
      "Technology": 0.51, "Healthcare": 0.08, "Consumer Discretionary": 0.14,
      "Financials": 0.05, "Communication Services": 0.16, "Industrials": 0.06
    }
  }
}
```

### 4.2 `GET /api/portfolio/progress/{requestId}` (SSE)

Server-Sent Events endpoint for real-time progress updates during analysis.

**Event stream:**
```
event: progress
data: {"phase": "FETCHING", "completed": 150, "total": 500, "message": "Fetching stock data... 150 of 500"}

event: progress
data: {"phase": "FETCHING", "completed": 350, "total": 500, "message": "Fetching stock data... 350 of 500"}

event: progress
data: {"phase": "SCORING", "completed": 0, "total": 5, "message": "Computing risk scores..."}

event: progress
data: {"phase": "COMPLETE", "completed": 5, "total": 5, "message": "Analysis complete"}
```

**Phases:** `VALIDATING` → `FETCHING` → `SCORING` → `COMPLETE`

### 4.3 `GET /api/portfolio/validate-ticker?ticker=AAPL`

```json
{ "ticker": "AAPL", "valid": true, "companyName": "Apple Inc." }
```
Called on-blur during manual entry.

### 4.4 `GET /api/benchmarks`

```json
[
  { "id": 1, "name": "S&P 500",  "ticker": "^GSPC", "market": "US" },
  { "id": 7, "name": "Nifty 50", "ticker": "^NSEI",  "market": "IN" }
]
```

---

## 5. Yahoo Finance Integration — Custom Thin Client

### 5.1 Why Not yahoofinancejava Library

The `sstrickx/yahoofinance-api:3.17.0` library is unsuitable for production use:
- 41+ open issues, minimally maintained
- Broken cookie/crumb authentication since mid-2023
- No built-in rate limiting or retry
- Detectable TLS fingerprint triggers Yahoo's anti-bot systems
- Does not validate corrupt crumb responses ("Too Many Requests" as crumb value)

### 5.2 Custom Client Architecture

```
┌──────────────────────────────────────────────────────────┐
│                 MarketDataProvider (interface)            │
│   fetchAll(holdings) → FetchResult                       │
│   fetchSingle(ticker) → EnrichedHolding                  │
│   validateTicker(ticker) → TickerValidation              │
└──────────────────────┬───────────────────────────────────┘
                       │ implements
┌──────────────────────▼───────────────────────────────────┐
│              YahooFinanceClient                           │
│                                                          │
│  ┌─────────────────┐  ┌──────────────────────────────┐  │
│  │OkHttpClient     │  │YahooSessionManager           │  │
│  │ (connection     │  │ - fetchConsentCookie()        │  │
│  │  pooling,       │  │ - fetchCrumbToken()           │  │
│  │  timeouts,      │  │ - validateCrumb(crumb)        │  │
│  │  browser UA)    │  │ - refreshSession()            │  │
│  └────────┬────────┘  │ - isSessionValid() → bool     │  │
│           │           └──────────────┬───────────────┘  │
│           │                          │                   │
│  ┌────────▼──────────────────────────▼───────────────┐  │
│  │              HTTP Request Layer                    │  │
│  │                                                    │  │
│  │  GET /v7/finance/quote?symbols=AAPL,MSFT,...      │  │
│  │      → price, market cap, company name             │  │
│  │                                                    │  │
│  │  GET /v10/finance/quoteSummary/{ticker}            │  │
│  │      ?modules=assetProfile,defaultKeyStatistics    │  │
│  │      → sector, industry, beta                      │  │
│  └───────────────────────┬───────────────────────────┘  │
│                          │                               │
│  ┌───────────────────────▼───────────────────────────┐  │
│  │           YahooResponseParser                      │  │
│  │  parseQuoteResponse(json) → List<QuoteData>        │  │
│  │  parseSummaryResponse(json) → ProfileData          │  │
│  └───────────────────────────────────────────────────┘  │
│                                                          │
│  ┌───────────────────────────────────────────────────┐  │
│  │           YahooRateLimiter                         │  │
│  │  Semaphore-based, 1 req/sec + random 1-3s jitter  │  │
│  └───────────────────────────────────────────────────┘  │
└──────────────────────────────────────────────────────────┘
```

### 5.3 Two-Phase Fetch Strategy

Yahoo Finance has two relevant endpoint types, each returning different data:

**Phase 1 — Batch Quote Fetch (1 HTTP call per batch of up to 50 tickers):**
```
GET /v7/finance/quote?symbols=AAPL,MSFT,GOOG,...&crumb={crumb}
Cookie: B={session_cookie}
User-Agent: Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 ...

Returns: price, marketCap, shortName, currency for all tickers in one call
```

**Phase 2 — Individual Profile Fetch (1 HTTP call per ticker, for sector + beta):**
```
GET /v10/finance/quoteSummary/AAPL?modules=assetProfile,defaultKeyStatistics&crumb={crumb}
Cookie: B={session_cookie}

Returns: sector, industry, beta for a single ticker
```

**Why two phases:**
- The `/v7/quote` endpoint supports multi-ticker batch calls but does NOT return sector or beta
- The `/v10/quoteSummary` endpoint returns sector + beta but only for ONE ticker per call
- Phase 1 gives us price/marketCap cheaply (1 call per 50 tickers)
- Phase 2 is the expensive part (1 call per ticker) — this is where concurrency + rate limiting matters

### 5.4 Fields Fetched

| Field | Endpoint | Used for |
|---|---|---|
| Current price | `/v7/quote` (batch) | Portfolio valuation |
| Market cap | `/v7/quote` (batch) | Market cap categorization |
| Company name | `/v7/quote` (batch) | Display |
| Currency | `/v7/quote` (batch) | Market auto-detection confirmation |
| Sector | `/v10/quoteSummary` (individual) | Sector diversification, benchmark similarity |
| Industry | `/v10/quoteSummary` (individual) | Display |
| Beta (3Y) | `/v10/quoteSummary` (individual) | Volatility score |

### 5.5 Market Cap Categorization

```
US Stocks:                          India Stocks (NSE):
  ≥ $10B     → Large Cap              ≥ ₹50,000 Cr  → Large Cap
  $2B – $10B → Mid Cap                ₹10,000 – ₹50,000 Cr → Mid Cap
  < $2B      → Small Cap              < ₹10,000 Cr  → Small Cap
```

### 5.6 Session Management (YahooSessionManager)

```
App Start / Session Expired
    │
    ▼
Step 1: GET https://fc.yahoo.com
    │     → Extract Set-Cookie "B" header
    │     → Store cookie value
    ▼
Step 2: GET https://query1.finance.yahoo.com/v1/test/getcrumb
    │     Cookie: B={cookie}
    │     → Receive crumb token as response body
    ▼
Step 3: Validate crumb
    │     → If crumb contains "Too Many" → session failed, wait & retry
    │     → If crumb is valid string → session ready
    ▼
Session Active (cookie + crumb pair)
    │
    │  used in all subsequent API calls as:
    │  ?crumb={crumb}  +  Cookie: B={cookie}
    │
    │  Refresh when:
    │  - Any API call returns HTTP 401
    │  - Cookie age > 5 minutes (proactive refresh)
```

### 5.7 Market Auto-Detection

No mixed-market portfolios in MVP. Auto-detect from tickers:

```java
public static String detectMarket(List<String> tickers) {
    boolean hasIndia = tickers.stream().anyMatch(t -> t.endsWith(".NS") || t.endsWith(".BO"));
    boolean hasUS = tickers.stream().anyMatch(t -> !t.endsWith(".NS") && !t.endsWith(".BO"));

    if (hasIndia && hasUS) {
        throw new MixedMarketException(
            "Portfolio contains both US and India tickers. Please submit a single-market portfolio."
        );
    }
    return hasIndia ? "IN" : "US";
}
```

---

## 6. Scoring Engine

Each scorer is a Spring `@Component` with `score(List<EnrichedHolding> holdings) → ScoreResult`.

```java
public record ScoreResult(
    int score,               // 0–100
    String label,            // e.g., "Moderate"
    String recommendation    // actionable text
) {}
```

### 6.1 Concentration Risk (HHI-based)

```
HHI = Σ (weight_i²) × 10000       (ranges 0 → 10000)
Score = max(0, 100 - (HHI / 100))
```

| HHI Range | Score | Label |
|---|---|---|
| 0 – 1000 | 80–100 | Well Diversified |
| 1000 – 2500 | 55–79 | Moderate |
| 2500 – 5000 | 30–54 | Concentrated |
| 5000+ | 0–29 | Highly Concentrated |

### 6.2 Sector Diversification (Shannon Entropy)

```
H = -Σ (w_s × log₂(w_s))     per-sector weight
Max_H = log₂(num_sectors)     perfect distribution
Score = (H / Max_H) × 100
```

### 6.3 Market Cap Distribution (Manhattan Distance from Ideal)

```
Ideal: [60% Large, 30% Mid, 10% Small]
Distance = Σ |actual_i - ideal_i|
Score = max(0, 100 - (Distance × 100))
```

### 6.4 Volatility Score (Beta-Weighted)

```
Portfolio Beta = Σ (weight_i × beta_i)
```

| Portfolio Beta | Score | Label |
|---|---|---|
| < 0.5 | 90–100 | Very Conservative |
| 0.5 – 0.8 | 70–89 | Conservative |
| 0.8 – 1.1 | 50–69 | Moderate |
| 1.1 – 1.5 | 30–49 | Aggressive |
| > 1.5 | 0–29 | Very Aggressive |

Null beta fallback: sector-average beta from hardcoded map.

### 6.5 Benchmark Similarity (Cosine Similarity)

```
User vector U = [w_Tech, w_Health, w_Finance, ...]   (11 GICS sectors)
Benchmark vector B = [b_Tech, b_Health, b_Finance, ...]
Similarity = (U · B) / (|U| × |B|)
Score = max_similarity_across_10_benchmarks × 100
```

---

## 7. Overall Score Composition

```
Overall Score = (ConcentrationRisk × 0.20)
             + (SectorDiversification × 0.20)
             + (MarketCapDistribution × 0.20)
             + (Volatility × 0.20)
             + (BenchmarkSimilarity × 0.20)
```

| Overall Score | Label |
|---|---|
| 80–100 | Low Risk |
| 60–79 | Moderate Risk |
| 40–59 | Elevated Risk |
| 0–39 | High Risk |

---

## 8. Frontend Design

**Single-page application** — no routing, one HTML file, served by Spring Boot static resources.

**CDN libraries (no npm):**
- `Chart.js` — pie chart, bar chart
- `chartjs-gauge` plugin — risk gauge dial
- No other dependencies

### Page Layout

```
┌─────────────────────────────────────────────────────┐
│  PortfolioPulse                          [header]   │
├─────────────────────────────────────────────────────┤
│  [Manual Entry Tab]   [CSV Upload Tab]              │
│                                                     │
│  Ticker    Units    [Add Row]                       │
│  ──────────────────────────────                     │
│  AAPL      10       [✓ valid]  [✕]                 │
│  TCS.NS    50       [✓ valid]  [✕]                 │
│                                                     │
│                [Analyze Portfolio →]                │
├─────────────────────────────────────────────────────┤
│  ┌───────────────────────────────────────────────┐  │
│  │ ▓▓▓▓▓▓▓▓▓▓▓▓▓▓▓░░░░░░░░░░ 60%               │  │
│  │ Fetching stock data... 300 of 500             │  │
│  └───────────────────────────────────────────────┘  │
├─────────────────────────────────────────────────────┤
│  ⚠ 3 holdings skipped (expand for details)         │
├─────────────────────────────────────────────────────┤
│  Overall Risk Score                                 │
│  ┌─────────────────────────────┐                   │
│  │     [GAUGE DIAL - 68]       │                   │
│  │     Moderate Risk           │                   │
│  └─────────────────────────────┘                   │
│                                                     │
│  ┌──────────────┐  ┌──────────────────────────┐    │
│  │ Sector       │  │ Benchmark Comparison      │    │
│  │ Pie Chart    │  │ Bar Chart (user vs bench) │    │
│  └──────────────┘  └──────────────────────────┘    │
│                                                     │
│  Sub-Score Breakdown                                │
│  ┌────────────┐ ┌────────────┐ ┌────────────┐      │
│  │Concentration│ │  Sector   │ │ Market Cap │      │
│  │ Risk: 72   │ │ Div.: 55  │ │ Dist.: 80  │      │
│  │ ▓▓▓▓▓▓▓░░░│ │ ▓▓▓▓▓░░░░░│ │ ▓▓▓▓▓▓▓▓░░│      │
│  │[Rec. text] │ │[Rec. text]│ │[Rec. text] │      │
│  └────────────┘ └────────────┘ └────────────┘      │
│  ┌────────────┐ ┌────────────┐                     │
│  │ Volatility │ │ Benchmark  │                     │
│  │ Score: 45  │ │ Sim.: 81  │                     │
│  │[Rec. text] │ │[Rec. text] │                     │
│  └────────────┘ └────────────┘                     │
│                                                     │
│  Holdings Table                                     │
│  Ticker | Company | Sector | Cap | Price | Wt% | β │
└─────────────────────────────────────────────────────┘
```

---

## 9. Key Maven Dependencies

```xml
<!-- HTTP Client (replaces yahoofinancejava) -->
<dependency>
  <groupId>com.squareup.okhttp3</groupId>
  <artifactId>okhttp</artifactId>
  <version>4.12.0</version>
</dependency>

<!-- Spring Boot starters -->
<dependency>
  <groupId>org.springframework.boot</groupId>
  <artifactId>spring-boot-starter-web</artifactId>
</dependency>
<dependency>
  <groupId>org.springframework.boot</groupId>
  <artifactId>spring-boot-starter-data-jpa</artifactId>
</dependency>

<!-- H2 -->
<dependency>
  <groupId>com.h2database</groupId>
  <artifactId>h2</artifactId>
  <scope>runtime</scope>
</dependency>

<!-- Jackson for JSON parsing -->
<dependency>
  <groupId>com.fasterxml.jackson.core</groupId>
  <artifactId>jackson-databind</artifactId>
</dependency>

<!-- Test -->
<dependency>
  <groupId>org.springframework.boot</groupId>
  <artifactId>spring-boot-starter-test</artifactId>
  <scope>test</scope>
</dependency>
```

---

## 10. application.properties

```properties
# H2
spring.datasource.url=jdbc:h2:mem:portfoliopulse
spring.datasource.driver-class-name=org.h2.Driver
spring.jpa.database-platform=org.hibernate.dialect.H2Dialect
spring.jpa.hibernate.ddl-auto=create
spring.h2.console.enabled=true

# Server
server.port=8080

# Yahoo Finance — Custom Client
app.yahoo.base-url=https://query1.finance.yahoo.com
app.yahoo.batch-size=50
app.yahoo.pool-size=10
app.yahoo.rate-limit-per-sec=1
app.yahoo.jitter-min-ms=1000
app.yahoo.jitter-max-ms=3000
app.yahoo.timeout-connect-ms=5000
app.yahoo.timeout-read-ms=5000
app.yahoo.retry-max=1
app.yahoo.retry-delay-ms=200
app.yahoo.session-max-age-sec=300
app.yahoo.user-agent=Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36

# Portfolio limits
app.portfolio.max-holdings=5000
```

---

## 11. Open Questions / Post-MVP Considerations

| Item | MVP Decision | Post-MVP Option |
|---|---|---|
| Benchmark compositions | Static JSON seeded at startup | Periodic refresh via index ETF holdings |
| Null beta handling | Sector-average fallback | Historical price-based beta computation |
| Mixed-market portfolios | Rejected with error | Support via currency conversion |
| Data freshness | Fetched per request, no caching | Redis cache with 15-min TTL |
| Yahoo Finance reliability | Custom client with retry | Add Alpha Vantage / Twelve Data as fallback provider |
| Database | H2 in-memory | PostgreSQL with portfolio save/load |
| Progress tracking | SSE streaming | WebSocket for bidirectional communication |
| Portfolio size cap | 5000 stocks | Raise with paid data provider |
