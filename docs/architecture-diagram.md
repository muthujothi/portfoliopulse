# PortfolioPulse — System Architecture Diagram

## Full System Architecture

```mermaid
graph TD
    subgraph BROWSER["Browser — Vanilla HTML + JS"]
        UI_INPUT["Portfolio Input\n(Manual Entry / CSV Upload)"]
        UI_PROGRESS["Progress Bar\n(SSE Listener)"]
        UI_CHARTS["Chart.js Visualizations\n(Gauge · Pie · Bar)"]
        UI_RESULTS["Sub-score Cards\n+ Recommendations\n+ Holdings Table"]
    end

    subgraph SPRING["Spring Boot Application"]

        subgraph CONTROLLER["Controller Layer"]
            C1["POST /api/portfolio/analyze"]
            C2["GET /api/portfolio/progress/{id}"]
            C3["GET /api/portfolio/result/{id}"]
            C4["GET /api/portfolio/validate-ticker"]
            C5["GET /api/benchmarks"]
        end

        subgraph SERVICE["Service Layer"]
            PAS["PortfolioAnalysisService\n(Orchestrator)"]
            PT["ProgressTracker\n(SSE Emitter Registry)"]
            RC["ResultCache\n(ConcurrentHashMap, TTL 10min)"]
        end

        subgraph SCORING["Scoring Engine"]
            S1["ConcentrationRiskScorer\n(HHI)"]
            S2["SectorDiversificationScorer\n(Shannon Entropy)"]
            S3["MarketCapScorer\n(Manhattan Distance)"]
            S4["VolatilityScorer\n(Beta-Weighted)"]
            S5["BenchmarkSimilarityScorer\n(Cosine Similarity)"]
            OS["Overall Score\n(Equal 20% each)"]
        end

        subgraph CLIENT["Market Data Client"]
            MDP["MarketDataProvider\n«interface»"]
            YFC["YahooFinanceClient"]
            YSM["YahooSessionManager\n(Cookie + Crumb Lifecycle)"]
            YRL["YahooRateLimiter\n(Semaphore + 1-3s Jitter)"]
            YRP["YahooResponseParser\n(JSON → Domain Objects)"]
            SPC["StockProfileCache\n(24h in-memory TTL)"]
        end

        subgraph CONFIG["Config / Startup"]
            AC["AsyncConfig\n(ExecutorService Bean)"]
            BDS["BenchmarkDataSeeder\n(CommandLineRunner)"]
        end

    end

    subgraph H2["H2 In-Memory Database"]
        T1[("benchmarks")]
        T2[("benchmark_sector_weights")]
    end

    subgraph YAHOO["Yahoo Finance REST API"]
        YA1["GET /v7/finance/quote\n?symbols=AAPL,MSFT,...\n(Batch: 50 tickers per call)"]
        YA2["GET /v10/finance/quoteSummary\n/{ticker}\n(Individual: sector + beta)"]
        YA3["GET /v1/test/getcrumb\n(Session auth)"]
    end

    %% Browser → Controller
    UI_INPUT -->|"POST /analyze (JSON)"| C1
    UI_INPUT -->|"GET /validate-ticker"| C4
    UI_PROGRESS -->|"SSE subscribe"| C2
    UI_RESULTS -.->|"GET /result/{id}"| C3

    %% Controller → Service
    C1 -->|"submit async"| PAS
    C2 --> PT
    C3 --> RC
    C5 --> T1

    %% Service → Scoring
    PAS -->|"FetchResult"| S1
    PAS --> S2
    PAS --> S3
    PAS --> S4
    PAS --> S5
    S1 & S2 & S3 & S4 & S5 --> OS
    OS -->|"store result"| RC

    %% Service → Client
    PAS -->|"fetchAll(holdings)"| MDP
    MDP --> YFC

    %% Client internals
    YFC --> YSM
    YFC --> YRL
    YFC --> YRP
    YFC --> SPC

    %% Client → Yahoo Finance
    YFC -->|"Phase 1: batch quotes"| YA1
    YFC -->|"Phase 2: individual profiles\n(cache miss only)"| YA2
    YSM -->|"session init / refresh"| YA3

    %% Seeder → H2
    BDS -->|"seed at startup"| T1
    BDS --> T2

    %% Scoring reads benchmarks
    S5 -->|"read sector vectors"| T2

    %% Progress events
    PAS -->|"emit events"| PT

    %% Styles
    classDef browser fill:#dbeafe,stroke:#3b82f6,color:#1e3a5f
    classDef controller fill:#ede9fe,stroke:#7c3aed,color:#2e1065
    classDef service fill:#fef3c7,stroke:#d97706,color:#451a03
    classDef scoring fill:#dcfce7,stroke:#16a34a,color:#052e16
    classDef client fill:#ffe4e6,stroke:#e11d48,color:#4c0519
    classDef config fill:#f1f5f9,stroke:#64748b,color:#1e293b
    classDef db fill:#fdf4ff,stroke:#a855f7,color:#3b0764
    classDef yahoo fill:#fff7ed,stroke:#ea580c,color:#431407

    class UI_INPUT,UI_PROGRESS,UI_CHARTS,UI_RESULTS browser
    class C1,C2,C3,C4,C5 controller
    class PAS,PT,RC service
    class S1,S2,S3,S4,S5,OS scoring
    class MDP,YFC,YSM,YRL,YRP,SPC client
    class AC,BDS config
    class T1,T2 db
    class YA1,YA2,YA3 yahoo
```

---

## Data Flow Diagram — Analyze Request

```mermaid
sequenceDiagram
    actor User
    participant FE as Frontend (Browser)
    participant API as Spring Boot API
    participant Cache as StockProfileCache
    participant YFC as YahooFinanceClient
    participant YF as Yahoo Finance API
    participant DB as H2 (Benchmarks)
    participant SE as Scoring Engine

    User->>FE: Submit portfolio (tickers + units)
    FE->>FE: Validate all tickers same market
    FE->>API: POST /api/portfolio/analyze

    API->>API: Validate request (max 100 stocks, no duplicates)
    API->>API: Generate requestId
    API-->>FE: 202 Accepted { requestId }

    FE->>API: GET /api/portfolio/progress/{requestId} (SSE)
    API-->>FE: SSE stream open

    par Phase 1 — Batch Quote Fetch
        API->>YFC: fetchAll(holdings)
        YFC->>YF: GET /v7/quote?symbols=AAPL,MSFT,... (50 per call)
        YF-->>YFC: price, marketCap, name, currency
        API-->>FE: SSE: {phase: FETCHING, completed: 0, total: N}
    end

    par Phase 2 — Individual Profile Fetch (per ticker)
        loop For each ticker (rate-limited: 1 req/sec)
            YFC->>Cache: get(ticker)
            alt Cache hit
                Cache-->>YFC: {sector, beta} (from cache)
            else Cache miss
                YFC->>YF: GET /v10/quoteSummary/{ticker}
                YF-->>YFC: sector, industry, beta
                YFC->>Cache: put(ticker, profile)
            end
            API-->>FE: SSE: {phase: FETCHING, completed: i, total: N}
        end
    end

    YFC-->>API: FetchResult(enrichedHoldings, skippedHoldings)
    API->>API: normalizeWeights(enrichedHoldings)
    API-->>FE: SSE: {phase: SCORING}

    API->>DB: load benchmark sector vectors
    DB-->>API: 10 benchmark weight maps

    API->>SE: score(enrichedHoldings, benchmarks)
    SE-->>API: 5 SubScoreResults + overallScore

    API->>API: build PortfolioAnalysisResponse
    API->>API: store in ResultCache (TTL 10 min)
    API-->>FE: SSE: {phase: COMPLETE}

    FE->>API: GET /api/portfolio/result/{requestId}
    API-->>FE: PortfolioAnalysisResponse (JSON)

    FE->>FE: Render gauge, pie chart, bar chart
    FE->>FE: Render sub-score cards + recommendations
    FE->>FE: Show skipped tickers warning (if any)
    FE-->>User: Results displayed
```

---

## Retry & Fallback Flow

```mermaid
flowchart TD
    START([fetchProfile ticker]) --> ATT1[Attempt 1\nGET /v10/quoteSummary]

    ATT1 --> R1{HTTP Response}

    R1 -->|200 + full data| PARSE[Parse sector + beta]
    R1 -->|200 + null beta| FALLBACK_B[Use sector-avg beta\nSet betaIsFallback=true]
    R1 -->|200 + null sector| RETRY_S[Retry once]
    R1 -->|401 Unauthorized| REFRESH[Refresh session\ncookie + crumb]
    R1 -->|429 Too Many Req| WAIT429[Wait 5s]
    R1 -->|Network error| WAIT200[Wait 200ms]
    R1 -->|Ticker not found| SKIP1([SkippedHolding\nTicker not found])

    FALLBACK_B --> PARSE
    PARSE --> CACHE[Store in StockProfileCache\nTTL 24h]
    CACHE --> DONE([EnrichedHolding])

    RETRY_S --> ATT2S{Attempt 2}
    ATT2S -->|sector found| PARSE
    ATT2S -->|still null| UNKNOWN[Mark sector as Unknown]
    UNKNOWN --> PARSE

    REFRESH --> ATT2A[Attempt 2]
    WAIT429 --> ATT2B[Attempt 2]
    WAIT200 --> ATT2C[Attempt 2]

    ATT2A & ATT2B & ATT2C --> R2{HTTP Response}
    R2 -->|Success| PARSE
    R2 -->|Failure| SKIP2([SkippedHolding\nData unavailable after retry])

    classDef success fill:#dcfce7,stroke:#16a34a
    classDef skip fill:#fee2e2,stroke:#dc2626
    classDef wait fill:#fef3c7,stroke:#d97706
    classDef normal fill:#f1f5f9,stroke:#64748b

    class DONE,CACHE,PARSE,FALLBACK_B,UNKNOWN success
    class SKIP1,SKIP2 skip
    class WAIT429,WAIT200,REFRESH,RETRY_S wait
```
