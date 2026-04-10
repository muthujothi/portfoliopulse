# PortfolioPulse — System Design Deep Dive

**Revision 2 — Updated 2026-04-10**
Changes from Rev 1: Custom thin client replacing yahoofinancejava, revised rate limiting
to match Yahoo Finance's actual enforcement (1 req/sec), two-phase fetch strategy,
SSE progress feedback, session management with crumb validation.

---

## 1. Yahoo Finance Call Model

There are two distinct data flows, with fundamentally different characteristics.

### 1.1 Benchmark Seeding (Startup — Zero Yahoo Finance Calls)

```
App Startup
    │
    ▼
BenchmarkDataSeeder (CommandLineRunner)
    │
    │  reads local file
    ▼
resources/data/benchmark-compositions.json
    │
    │  parses + inserts
    ▼
H2: benchmarks + benchmark_sector_weights
```

Fully static. No network dependency. Human-editable JSON, version-controlled.

### 1.2 Real-Time Stock Data Fetch (Per Analyze Request)

```
User submits portfolio (N tickers, max 5000)
    │
    ▼
PortfolioAnalysisService
    │
    │  validates: same market, no duplicates, units > 0
    ▼
YahooFinanceClient.fetchAll(holdings)
    │
    │  ┌─────────────────────────────────────────────────────┐
    │  │  Phase 1: Batch quote fetch (/v7/quote)             │
    │  │           50 tickers per HTTP call                   │
    │  │           Returns: price, marketCap, name, currency  │
    │  │                                                      │
    │  │  Phase 2: Individual profile fetch (/v10/summary)    │
    │  │           1 ticker per HTTP call                     │
    │  │           Returns: sector, industry, beta            │
    │  │           Concurrent + rate-limited                   │
    │  │                                                      │
    │  │  Phase 3: Merge + handle failures                    │
    │  └─────────────────────────────────────────────────────┘
    │
    │  Emits SSE progress events during fetch
    ▼
FetchResult(enrichedHoldings, skippedHoldings)
    │
    │  normalizeWeights() on enriched only
    ▼
Scoring Engine → PortfolioAnalysisResponse
```

---

## 2. Yahoo Finance Rate Limit Reality

Yahoo Finance's API is unofficial and undocumented. Since November 2024, enforcement
has tightened significantly. The following is based on community-observed behavior.

### 2.1 What We Know

| Signal | Observed Behavior |
|---|---|
| **Rate limit threshold** | ~200-300 requests per session before 429 errors |
| **Safe sustained rate** | ~1 request/second (60/min) |
| **Detection methods** | IP reputation, TLS fingerprinting (JA3/JA4), User-Agent, request patterns |
| **Rate limit scope** | Per-IP, not per-session or per-cookie |
| **Error codes** | 429 (Too Many Requests), 401 (expired crumb), 403 (IP ban) |
| **Crumb corruption** | Rate-limited crumb endpoint returns "Too Many Requests" as crumb string |
| **Infrastructure bias** | Cloud/VPN IPs blocked more aggressively than residential IPs |

### 2.2 Per-Endpoint Behavior

| Endpoint | Batch? | Rate Sensitivity |
|---|---|---|
| `/v1/test/getcrumb` | No | Very sensitive — 429 here cascades to total failure |
| `/v7/finance/quote?symbols=A,B,C` | Yes (up to ~50) | Moderate — one call covers many tickers |
| `/v10/finance/quoteSummary/{ticker}` | No | High — 1 call per ticker, main rate limit pressure |

### 2.3 Why yahoofinancejava Library Was Dropped

- 41+ open issues, minimally maintained since 2023
- Broken cookie/crumb authentication (Issue #211, #206, #228, #229)
- No built-in rate limiting, retry, or crumb validation
- Default TLS fingerprint and User-Agent are detectable by Yahoo's anti-bot systems
- Does not check for corrupt crumb values, leading to silent failures

---

## 3. Custom Thin Client Design

### 3.1 Component Overview

```
┌──────────────────────────────────────────────────────────────────┐
│                     YahooFinanceClient                            │
│                                                                   │
│  ┌────────────────────┐    ┌──────────────────────────────────┐  │
│  │ YahooSessionManager│    │        OkHttpClient               │  │
│  │                    │    │  - Connection pool (5 conns)      │  │
│  │  cookie: String    │    │  - Connect timeout: 5s            │  │
│  │  crumb:  String    │    │  - Read timeout: 5s               │  │
│  │  createdAt: Instant│    │  - Browser User-Agent header      │  │
│  │                    │    │  - Accept: text/html,application/ │  │
│  │  fetchSession()    │    │    json                           │  │
│  │  refreshIfNeeded() │    └──────────────────────────────────┘  │
│  │  isValid() → bool  │                                          │
│  │  validateCrumb()   │    ┌──────────────────────────────────┐  │
│  └────────────────────┘    │      YahooRateLimiter             │  │
│                            │  - Semaphore(1)                   │  │
│  ┌────────────────────┐    │  - Release after 1s + jitter      │  │
│  │YahooResponseParser │    │  - Jitter: random 1000–3000ms     │  │
│  │                    │    │                                    │  │
│  │ parseQuote(json)   │    │  acquire() → execute → delayed    │  │
│  │ parseSummary(json) │    │                        release()   │  │
│  └────────────────────┘    └──────────────────────────────────┘  │
└──────────────────────────────────────────────────────────────────┘
```

### 3.2 Session Management Flow

```
                    ┌──────────────────┐
                    │  Need a session?  │
                    └────────┬─────────┘
                             │
                   ┌─────────▼──────────┐
                   │ Is current session  │───── Yes ──► Use it
                   │ valid? (< 5 min old │
                   │ AND crumb is valid) │
                   └─────────┬──────────┘
                             │ No
                             ▼
                   GET https://fc.yahoo.com
                             │
                             ▼
                   Extract "B" cookie from Set-Cookie header
                             │
                             ▼
                   GET /v1/test/getcrumb
                   Cookie: B={cookie}
                             │
                             ▼
                   ┌─────────────────────┐
                   │ Crumb response body  │
                   └─────────┬───────────┘
                             │
                   ┌─────────▼───────────────────┐
                   │ Contains "Too Many" or       │── Yes ──► Wait 60s, retry
                   │ "Request" or is empty?        │           (max 3 attempts)
                   └─────────┬───────────────────┘
                             │ No
                             ▼
                   Store cookie + crumb + timestamp
                   Session is active
```

```java
@Component
public class YahooSessionManager {

    private volatile String cookie;
    private volatile String crumb;
    private volatile Instant createdAt;
    private final OkHttpClient httpClient;
    private final ReentrantLock sessionLock = new ReentrantLock();

    private static final Duration MAX_AGE = Duration.ofSeconds(300);

    public boolean isValid() {
        return cookie != null
            && crumb != null
            && createdAt != null
            && Instant.now().isBefore(createdAt.plus(MAX_AGE));
    }

    /**
     * Thread-safe session refresh. Only one thread refreshes;
     * others wait and reuse the result.
     */
    public void refreshIfNeeded() {
        if (isValid()) return;
        sessionLock.lock();
        try {
            if (isValid()) return;  // double-check after acquiring lock
            fetchNewSession();
        } finally {
            sessionLock.unlock();
        }
    }

    private void fetchNewSession() {
        // Step 1: Get cookie from fc.yahoo.com
        // Step 2: Get crumb from /v1/test/getcrumb
        // Step 3: Validate crumb is not "Too Many Requests"
        // Step 4: Store cookie + crumb + createdAt
    }
}
```

### 3.3 Rate Limiter Design

Yahoo tolerates ~1 request/second sustained. We enforce this with a semaphore
plus random jitter to avoid predictable request patterns.

```java
@Component
public class YahooRateLimiter {

    private final Semaphore semaphore = new Semaphore(1);  // 1 concurrent request
    private final int jitterMinMs;
    private final int jitterMaxMs;
    private final Random random = new Random();

    public <T> T executeThrottled(Callable<T> task) throws Exception {
        semaphore.acquire();
        try {
            return task.call();
        } finally {
            int jitter = jitterMinMs + random.nextInt(jitterMaxMs - jitterMinMs);
            CompletableFuture.delayedExecutor(jitter, TimeUnit.MILLISECONDS)
                .execute(semaphore::release);
        }
    }
}
```

**Why Semaphore(1) + jitter instead of Semaphore(10):**
- Yahoo's rate limit is per-IP, not per-connection
- 10 concurrent requests from the same IP triggers 429 within seconds
- 1 concurrent request with 1-3s jitter gives ~0.3-1 req/sec — safely under the limit
- Trade-off: slower throughput, but reliable operation without 429 errors

---

## 4. Concurrency Architecture

### 4.1 The Challenge

With the 1 req/sec constraint, the concurrency model from Rev 1 (10 parallel threads)
would trigger rate limits. We need a hybrid approach:

- **Phase 1 (batch quotes):** Few HTTP calls, parallelism adds little value → sequential
- **Phase 2 (individual profiles):** Many HTTP calls, rate-limited → concurrent submission, serialized execution via rate limiter

### 4.2 Revised Design

```
                   List<HoldingRequest> (N tickers)
                               │
                               ▼
                ╔═══════════════════════════════╗
                ║  PHASE 1: Batch Quote Fetch    ║
                ║                               ║
                ║  Partition N tickers into      ║
                ║  groups of 50                  ║
                ║                               ║
                ║  For each group (sequential):  ║
                ║    GET /v7/quote?symbols=...   ║
                ║    → price, marketCap, name    ║
                ║                               ║
                ║  Rate: 1 call per 1-3 seconds  ║
                ║  50 tickers @ 1 call = fast    ║
                ╚═══════════════╤═══════════════╝
                                │
                                ▼
                ╔═══════════════════════════════╗
                ║  PHASE 2: Profile Fetch        ║
                ║                               ║
                ║  For each ticker (concurrent   ║
                ║  submission, serialized by     ║
                ║  rate limiter):                ║
                ║                               ║
                ║    CompletableFuture pool      ║
                ║         │                     ║
                ║    ┌────▼──────────────┐      ║
                ║    │ YahooRateLimiter  │      ║
                ║    │ Semaphore(1)      │      ║
                ║    │ 1 req at a time   │      ║
                ║    │ + 1-3s jitter     │      ║
                ║    └────┬─────────────┘      ║
                ║         │                     ║
                ║    GET /v10/quoteSummary/AAPL  ║
                ║    → sector, beta              ║
                ╚═══════════════╤═══════════════╝
                                │
                                ▼
                ╔═══════════════════════════════╗
                ║  PHASE 3: Merge & Handle      ║
                ║                               ║
                ║  Merge quote + profile data    ║
                ║  Collect skipped tickers       ║
                ║  Apply beta fallbacks          ║
                ║  → FetchResult                 ║
                ╚═══════════════════════════════╝
```

### 4.3 Revised Throughput Analysis

With 1 req/sec + 1-3s jitter (avg ~2s between requests):

| Portfolio Size | Phase 1 Calls | Phase 2 Calls | Total HTTP | Est. Time |
|---|---|---|---|---|
| 10 stocks | 1 | 10 | 11 | ~22s |
| 50 stocks | 1 | 50 | 51 | ~1.5 min |
| 100 stocks | 2 | 100 | 102 | ~3.5 min |
| 500 stocks | 10 | 500 | 510 | ~17 min |
| 1,000 stocks | 20 | 1000 | 1020 | ~34 min |
| 5,000 stocks | 100 | 5000 | 5100 | ~2.8 hrs |

**This is significantly slower than Rev 1's estimates.** The 1 req/sec Yahoo Finance
constraint is the bottleneck. For MVP with retail investors (typical portfolio: 10-30 stocks),
~30-60 seconds is acceptable. For large portfolios, this is a problem.

### 4.4 Optimization: Phase 2 Batching via Sector Cache

To reduce Phase 2 calls, we can observe that:
- Many popular stocks share tickers across portfolios
- Sector and beta change infrequently (weeks/months)

**Optimization:** Use an in-memory cache (ConcurrentHashMap) for Phase 2 data:

```java
@Component
public class StockProfileCache {

    // ticker → {sector, beta, industry, cachedAt}
    private final ConcurrentHashMap<String, CachedProfile> cache = new ConcurrentHashMap<>();

    private static final Duration TTL = Duration.ofHours(24);  // sector/beta are stable

    public Optional<CachedProfile> get(String ticker) {
        CachedProfile p = cache.get(ticker);
        if (p != null && Instant.now().isBefore(p.cachedAt().plus(TTL))) {
            return Optional.of(p);
        }
        return Optional.empty();
    }

    public void put(String ticker, CachedProfile profile) {
        cache.put(ticker, profile);
    }
}
```

**Impact on throughput with cache (warm cache scenario):**

| Portfolio Size | Phase 1 | Phase 2 (cache miss) | Est. Time |
|---|---|---|---|
| 10 stocks | 1 call | 0 (all cached) | ~2s |
| 50 stocks | 1 call | 5 (90% cached) | ~12s |
| 100 stocks | 2 calls | 20 (80% cached) | ~44s |

The first analysis for a set of tickers is slow; subsequent analyses for overlapping
tickers are fast. This aligns with the typical retail investor pattern of analyzing
their portfolio multiple times with small changes.

### 4.5 Revised Portfolio Size Cap

Given the throughput reality:

| Cap | Worst Case (cold cache) | Acceptable? |
|---|---|---|
| 50 stocks | ~1.5 min | Yes — good for MVP |
| 100 stocks | ~3.5 min | Borderline |
| 500 stocks | ~17 min | No |

**Revised recommendation: Cap at 100 stocks for MVP.** Most retail investors hold
10-30 stocks. Institutions holding 500+ stocks should use a paid data provider.

If you want to support larger portfolios in MVP, we could increase the rate limit
risk (e.g., 2-3 req/sec) and accept occasional 429 errors handled by retry.

---

## 5. Retry & Fallback Strategy

### 5.1 Design Principles

1. **Retry per-ticker, not per-batch** — one bad ticker doesn't penalize others
2. **Short retry** — 200ms wait, max 2 attempts total (1 original + 1 retry)
3. **Crumb-aware retry** — if 401 detected, refresh session first, then retry
4. **Rate-limit-aware retry** — if 429 detected, wait longer (5s), then retry
5. **Graceful degradation** — failed tickers excluded from scoring, reported to user

### 5.2 Failure Modes & Handling

| Failure | Detection | Handling |
|---|---|---|
| Ticker not found | null in quote response | Skip immediately, no retry |
| Network timeout | SocketTimeoutException | Retry once after 200ms |
| Rate limited (429) | HTTP 429 response | Retry once after 5s |
| Auth expired (401) | HTTP 401 response | Refresh session, retry once |
| Corrupt crumb | Crumb = "Too Many Requests" | Refresh session, wait 60s |
| Partial data (null beta) | null in JSON response | Sector-average beta fallback |
| Partial data (null sector) | null in JSON response | Retry once, then mark "Unknown" |
| Yahoo Finance down | ConnectionException | Retry once after 200ms, then skip |

### 5.3 Per-Ticker Fetch Flow (Phase 2)

```
fetchProfile(ticker)
    │
    ├── Attempt 1: GET /v10/quoteSummary/{ticker}
    │   │
    │   ├── HTTP 200 + valid data ──────────────► Parse → CachedProfile
    │   │
    │   ├── HTTP 200 + null beta ───────────────► Use sector-avg fallback, flag it
    │   │
    │   ├── HTTP 200 + null sector ─────────────► Retry once → if still null → "Unknown"
    │   │
    │   ├── HTTP 401 ──────────────┐
    │   │                          │ refresh session
    │   │                          ▼
    │   │                    Attempt 2 (retry)
    │   │                          │
    │   │                          ├── Success ──► Parse
    │   │                          └── Failure ──► SkippedHolding
    │   │
    │   ├── HTTP 429 ──────────────┐
    │   │                          │ wait 5s
    │   │                          ▼
    │   │                    Attempt 2 (retry)
    │   │                          │
    │   │                          ├── Success ──► Parse
    │   │                          └── Failure ──► SkippedHolding
    │   │
    │   └── Network error ─────────┐
    │                              │ wait 200ms
    │                              ▼
    │                        Attempt 2 (retry)
    │                              │
    │                              ├── Success ──► Parse
    │                              └── Failure ──► SkippedHolding
    ▼
```

### 5.4 Data Models

```java
public record FetchResult(
    List<EnrichedHolding> enrichedHoldings,
    List<SkippedHolding> skippedHoldings
) {
    public boolean hasSkippedHoldings() {
        return !skippedHoldings.isEmpty();
    }
}

public class EnrichedHolding {
    private String ticker;
    private String companyName;
    private String sector;
    private String marketCapCategory;   // "Large", "Mid", "Small"
    private BigDecimal price;
    private String currency;
    private int units;
    private BigDecimal value;           // price × units
    private BigDecimal weight;          // set during normalization
    private double beta;
    private boolean betaIsFallback;     // true if sector-avg was used
    private boolean sectorIsUnknown;    // true if sector couldn't be determined
}

public record SkippedHolding(
    String ticker,
    int units,
    String reason
) {}
```

### 5.5 Sector-Average Beta Fallback Map

```java
private static final Map<String, Double> SECTOR_AVG_BETA = Map.ofEntries(
    Map.entry("Technology",              1.20),
    Map.entry("Consumer Discretionary",  1.15),
    Map.entry("Communication Services",  1.10),
    Map.entry("Financials",              1.10),
    Map.entry("Industrials",             1.05),
    Map.entry("Materials",              1.00),
    Map.entry("Healthcare",              0.95),
    Map.entry("Energy",                  0.90),
    Map.entry("Real Estate",             0.80),
    Map.entry("Consumer Staples",        0.65),
    Map.entry("Utilities",               0.45)
);
private static final double DEFAULT_BETA = 1.0;  // when sector is also unknown
```

---

## 6. Weight Normalization After Skipped Tickers

When tickers are skipped, portfolio weights are recomputed on remaining holdings only.

```
Original:  AAPL (10), MSFT (5), BADTICKER (20), GOOG (8)
                ↓ fetch
Enriched:  AAPL ($1750), MSFT ($2100), GOOG ($1400)
Skipped:   BADTICKER → "Ticker not found"

Normalize:
  Total = $1750 + $2100 + $1400 = $5250
  AAPL  = 1750/5250 = 0.333
  MSFT  = 2100/5250 = 0.400
  GOOG  = 1400/5250 = 0.267
```

---

## 7. SSE Progress Feedback

### 7.1 Server Side

```java
@GetMapping(value = "/api/portfolio/progress/{requestId}",
            produces = MediaType.TEXT_EVENT_STREAM_VALUE)
public SseEmitter streamProgress(@PathVariable String requestId) {
    SseEmitter emitter = new SseEmitter(600_000L);  // 10 min timeout
    progressTracker.register(requestId, emitter);
    return emitter;
}
```

```java
@Component
public class ProgressTracker {

    private final ConcurrentHashMap<String, SseEmitter> emitters = new ConcurrentHashMap<>();

    public void emit(String requestId, ProgressEvent event) {
        SseEmitter emitter = emitters.get(requestId);
        if (emitter != null) {
            emitter.send(SseEmitter.event()
                .name("progress")
                .data(event));
        }
    }
}
```

### 7.2 Progress Events

```java
public record ProgressEvent(
    String phase,       // VALIDATING, FETCHING, SCORING, COMPLETE
    int completed,      // items done so far
    int total,          // total items
    String message      // human-readable status
) {}
```

**Event cadence during FETCHING phase:**
- Emit after every successful ticker fetch (Phase 2)
- For Phase 1 batch quotes, emit once per batch completion
- Total = number of tickers in portfolio

### 7.3 Client Side

```javascript
const evtSource = new EventSource(`/api/portfolio/progress/${requestId}`);
evtSource.addEventListener('progress', (e) => {
    const data = JSON.parse(e.data);
    updateProgressBar(data.completed, data.total);
    updateStatusMessage(data.message);
    if (data.phase === 'COMPLETE') {
        evtSource.close();
        fetchResults(requestId);
    }
});
```

---

## 8. Async Request Processing

Since large portfolios take minutes, the analyze endpoint should be async:

```
POST /api/portfolio/analyze
    │
    ├── Validate request (sync)
    ├── Generate requestId (UUID)
    ├── Submit analysis to ExecutorService (async)
    ├── Return immediately: { "requestId": "abc123" }
    │
    │   (client connects to SSE endpoint)
    │
    └── Background thread:
        ├── Phase 1: Batch quotes
        │   └── emit progress events
        ├── Phase 2: Individual profiles
        │   └── emit progress events per ticker
        ├── Phase 3: Score computation
        │   └── emit SCORING event
        ├── Store result in ConcurrentHashMap (TTL 10 min)
        └── emit COMPLETE event
```

```
GET /api/portfolio/result/{requestId}
    │
    └── Return stored PortfolioAnalysisResponse (or 404 if expired/not found)
```

This means the analyze endpoint returns **immediately** with a request ID, and the
client polls for the result after receiving the COMPLETE SSE event.

---

## 9. Thread Pool & Lifecycle

```java
@Configuration
public class AsyncConfig {

    @Bean(name = "analysisExecutor", destroyMethod = "shutdown")
    public ExecutorService analysisExecutor() {
        return Executors.newFixedThreadPool(
            Runtime.getRuntime().availableProcessors(),
            r -> {
                Thread t = new Thread(r, "analysis-worker");
                t.setDaemon(true);
                return t;
            }
        );
    }
}
```

**Two concerns, two pools:**
- `analysisExecutor` — runs the overall analysis workflow (1 thread per concurrent user request)
- Rate limiting is handled within the Yahoo client (semaphore) — NOT by thread pool sizing

---

## 10. Summary of Design Decisions

| Concern | Decision | Rationale |
|---|---|---|
| Yahoo Finance client | Custom thin client (OkHttp) | yahoofinancejava library is broken/unmaintained |
| Session management | Cookie + crumb with 5-min refresh, corrupt crumb detection | Yahoo requires auth since mid-2023 |
| Rate limiting | 1 req/sec + 1-3s random jitter via Semaphore(1) | Yahoo throttles at ~200 req/session; 1 req/sec is the safe floor |
| Batch optimization | `/v7/quote` batches 50 tickers per call (Phase 1) | Reduces HTTP calls for price/marketCap by 50x |
| Profile data | `/v10/quoteSummary` per ticker (Phase 2), cached 24h | Sector/beta are stable; cache avoids repeat calls |
| Retry policy | Per-ticker: 200ms for network, 5s for 429, session refresh for 401 | Different failures need different wait strategies |
| Skipped tickers | Excluded from scoring, weights renormalized, reported to user | Graceful degradation over hard failure |
| Portfolio cap | 100 stocks for MVP | 100 stocks ≈ 3.5 min cold cache, acceptable with progress bar |
| Progress feedback | SSE streaming from server, progress bar on client | User knows system is working for long-running analyses |
| Async processing | POST returns requestId immediately, result fetched separately | Prevents HTTP timeout for large portfolios |
| Market detection | Auto-detect from ticker suffix (.NS/.BO = India, else = US) | No mixed-market portfolios in MVP |
| Currency handling | Single currency per portfolio — no conversion needed | Follows from single-market constraint |
| Overall score weights | Equal: 20% × 5 sub-scores | Simple, fair, adjustable post-MVP |
| MarketDataProvider | Interface with YahooFinanceClient implementation | Swap to Alpha Vantage/Twelve Data later without touching scoring engine |
