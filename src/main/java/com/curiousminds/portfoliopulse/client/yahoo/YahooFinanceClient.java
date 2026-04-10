package com.curiousminds.portfoliopulse.client.yahoo;

import com.curiousminds.portfoliopulse.client.yahoo.dto.ProfileData;
import com.curiousminds.portfoliopulse.client.yahoo.dto.QuoteData;
import com.curiousminds.portfoliopulse.model.domain.EnrichedHolding;
import com.curiousminds.portfoliopulse.model.domain.FetchResult;
import com.curiousminds.portfoliopulse.model.domain.SkippedHolding;
import com.curiousminds.portfoliopulse.model.request.HoldingRequest;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Component
public class YahooFinanceClient implements MarketDataProvider {

    private static final Logger log = LoggerFactory.getLogger(YahooFinanceClient.class);

    // Market cap thresholds (USD)
    private static final BigDecimal LARGE_CAP_THRESHOLD = new BigDecimal("10000000000");  // $10B
    private static final BigDecimal MID_CAP_THRESHOLD   = new BigDecimal("2000000000");   // $2B

    // Sector-average betas used when Yahoo returns null beta
    private static final Map<String, Double> SECTOR_AVG_BETA = buildSectorAvgBeta();
    private static final double DEFAULT_BETA = 1.0;

    private final OkHttpClient httpClient;
    private final YahooSessionManager sessionManager;
    private final YahooRateLimiter rateLimiter;
    private final YahooResponseParser responseParser;
    private final StockProfileCache profileCache;

    private final String baseUrl;
    private final String userAgent;
    private final int batchSize;
    private final long retryDelayMs;
    private final long retryDelay429Ms;

    public YahooFinanceClient(
            OkHttpClient httpClient,
            YahooSessionManager sessionManager,
            YahooRateLimiter rateLimiter,
            YahooResponseParser responseParser,
            StockProfileCache profileCache,
            @Value("${app.yahoo.base-url}") String baseUrl,
            @Value("${app.yahoo.user-agent:Mozilla/5.0}") String userAgent,
            @Value("${app.yahoo.batch-size:50}") int batchSize,
            @Value("${app.yahoo.retry-delay-ms:200}") long retryDelayMs,
            @Value("${app.yahoo.retry-delay-429-ms:5000}") long retryDelay429Ms) {
        this.httpClient = httpClient;
        this.sessionManager = sessionManager;
        this.rateLimiter = rateLimiter;
        this.responseParser = responseParser;
        this.profileCache = profileCache;
        this.baseUrl = baseUrl;
        this.userAgent = userAgent;
        this.batchSize = batchSize;
        this.retryDelayMs = retryDelayMs;
        this.retryDelay429Ms = retryDelay429Ms;
    }

    @Override
    public FetchResult fetchAll(List<HoldingRequest> holdings) {
        sessionManager.refreshIfNeeded();

        // Phase 1 — batch quote fetch (price, marketCap, name, currency)
        Map<String, QuoteData> quotes = fetchBatchQuotes(holdings);

        // Phase 2 — individual profile fetch (sector, beta) with rate limiting + caching
        List<EnrichedHolding> enriched = new ArrayList<>();
        List<SkippedHolding> skipped  = new ArrayList<>();

        for (HoldingRequest holding : holdings) {
            String ticker = holding.getTicker();
            QuoteData quote = quotes.get(ticker.toUpperCase());

            if (quote == null) {
                log.info("Ticker {} not found in quote response — skipping", ticker);
                skipped.add(new SkippedHolding(ticker, holding.getUnits(), "Ticker not found"));
                continue;
            }

            ProfileData profile = fetchProfileWithRetry(ticker);
            if (profile == null) {
                log.info("Profile unavailable for {} after retry — skipping", ticker);
                skipped.add(new SkippedHolding(ticker, holding.getUnits(), "Profile data unavailable after retry"));
                continue;
            }

            enriched.add(buildEnrichedHolding(holding, quote, profile));
        }

        return new FetchResult(enriched, skipped);
    }

    // ── Phase 1: batch quotes ──────────────────────────────────────────────

    private Map<String, QuoteData> fetchBatchQuotes(List<HoldingRequest> holdings) {
        Map<String, QuoteData> result = new LinkedHashMap<>();
        List<String> tickers = holdings.stream().map(HoldingRequest::getTicker).toList();

        for (int i = 0; i < tickers.size(); i += batchSize) {
            List<String> batch = tickers.subList(i, Math.min(i + batchSize, tickers.size()));
            String symbols = String.join(",", batch);

            try {
                String url = baseUrl + "/v7/finance/quote?symbols="
                        + URLEncoder.encode(symbols, StandardCharsets.UTF_8)
                        + "&crumb=" + URLEncoder.encode(sessionManager.getCrumb(), StandardCharsets.UTF_8);

                String body = executeGet(url);
                List<QuoteData> quotes = responseParser.parseQuoteResponse(body);
                for (QuoteData q : quotes) {
                    result.put(q.symbol().toUpperCase(), q);
                }
            } catch (Exception e) {
                log.error("Failed to fetch batch quotes for symbols {}: {}", symbols, e.getMessage());
            }
        }

        return result;
    }

    // ── Phase 2: individual profiles ──────────────────────────────────────

    /**
     * Fetches the stock profile (sector + beta) with:
     * - Cache check first
     * - Rate-limited HTTP call
     * - One retry on 401, 429, or network error
     * - One retry on null sector, marks as "Unknown" if still null after retry
     * - Sector-average beta fallback on null beta
     */
    private ProfileData fetchProfileWithRetry(String ticker) {
        Optional<ProfileData> cached = profileCache.get(ticker);
        if (cached.isPresent()) {
            log.debug("Profile cache hit for {}", ticker);
            return cached.get();
        }

        // Attempt 1
        ProfileResponse r1 = executeProfileFetch(ticker);

        if (!r1.isOk()) {
            // Apply delay appropriate to the error type
            if (r1.status() == 401) {
                log.info("401 on profile fetch for {} — invalidating session and retrying", ticker);
                sessionManager.invalidate();
                sessionManager.refreshIfNeeded();
            } else if (r1.status() == 429) {
                log.info("429 on profile fetch for {} — waiting {}ms before retry", ticker, retryDelay429Ms);
                sleep(retryDelay429Ms);
            } else {
                log.debug("HTTP {} on profile fetch for {} — waiting {}ms before retry", r1.status(), ticker, retryDelayMs);
                sleep(retryDelayMs);
            }

            // Attempt 2
            ProfileResponse r2 = executeProfileFetch(ticker);
            if (!r2.isOk()) {
                log.warn("Profile fetch failed for {} after retry (status={})", ticker, r2.status());
                return null;
            }
            r1 = r2;
        }

        // Parse the successful response
        ProfileData profile = responseParser.parseSummaryResponse(r1.body());
        if (profile == null) return null;

        // If sector is null, retry once
        if (profile.sector() == null) {
            log.debug("Null sector in profile for {} — retrying once", ticker);
            sleep(retryDelayMs);
            ProfileResponse r3 = executeProfileFetch(ticker);
            if (r3.isOk()) {
                ProfileData retryProfile = responseParser.parseSummaryResponse(r3.body());
                if (retryProfile != null && retryProfile.sector() != null) {
                    profile = retryProfile;
                } else {
                    // Still null — mark as Unknown
                    profile = new ProfileData("Unknown", profile.industry(), profile.beta());
                }
            } else {
                profile = new ProfileData("Unknown", profile.industry(), profile.beta());
            }
        }

        // beta may be null here — the fallback is applied in buildEnrichedHolding so that
        // betaIsFallback=true can be recorded on the EnrichedHolding.
        profileCache.put(ticker, profile);
        return profile;
    }

    private ProfileResponse executeProfileFetch(String ticker) {
        try {
            return rateLimiter.executeThrottled(() -> {
                sessionManager.refreshIfNeeded();
                String url = baseUrl + "/v10/finance/quoteSummary/" + ticker
                        + "?modules=assetProfile%2CdefaultKeyStatistics"
                        + "&crumb=" + URLEncoder.encode(sessionManager.getCrumb(), StandardCharsets.UTF_8);

                Request request = buildAuthenticatedRequest(url);
                try (Response response = httpClient.newCall(request).execute()) {
                    String body = response.body() != null ? response.body().string() : "";
                    return new ProfileResponse(response.code(), body);
                }
            });
        } catch (Exception e) {
            log.warn("Network error fetching profile for {}: {}", ticker, e.getMessage());
            return new ProfileResponse(-1, "");
        }
    }

    // ── Enrichment ────────────────────────────────────────────────────────

    private EnrichedHolding buildEnrichedHolding(HoldingRequest req, QuoteData quote, ProfileData profile) {
        EnrichedHolding h = new EnrichedHolding();
        h.setTicker(quote.symbol());
        h.setCompanyName(quote.shortName());
        h.setCurrency(quote.currency());
        h.setUnits(req.getUnits());

        BigDecimal price = quote.price() != null ? quote.price() : BigDecimal.ZERO;
        h.setPrice(price);
        h.setValue(price.multiply(BigDecimal.valueOf(req.getUnits())));
        h.setMarketCapCategory(classifyMarketCap(quote.marketCap()));

        String sector = profile.sector() != null ? profile.sector() : "Unknown";
        h.setSector(sector);
        h.setSectorIsUnknown("Unknown".equals(sector));

        // Beta: profile already has fallback applied (null → sector avg)
        boolean betaIsFallback = profile.beta() == null;
        double beta = betaIsFallback
                ? SECTOR_AVG_BETA.getOrDefault(sector, DEFAULT_BETA)
                : profile.beta();
        h.setBeta(beta);
        h.setBetaIsFallback(betaIsFallback);

        return h;
    }

    private String classifyMarketCap(BigDecimal marketCap) {
        if (marketCap == null) return "Small";
        if (marketCap.compareTo(LARGE_CAP_THRESHOLD) >= 0) return "Large";
        if (marketCap.compareTo(MID_CAP_THRESHOLD) >= 0) return "Mid";
        return "Small";
    }

    // ── HTTP helpers ──────────────────────────────────────────────────────

    private String executeGet(String url) throws IOException {
        Request request = buildAuthenticatedRequest(url);
        try (Response response = httpClient.newCall(request).execute()) {
            if (response.body() == null) return "";
            return response.body().string();
        }
    }

    private Request buildAuthenticatedRequest(String url) {
        Request.Builder builder = new Request.Builder()
                .url(url)
                .header("User-Agent", userAgent)
                .header("Accept", "application/json");

        String cookie = sessionManager.getCookie();
        if (cookie != null && !cookie.isBlank()) {
            builder.header("Cookie", cookie);
        }
        return builder.build();
    }

    private void sleep(long ms) {
        if (ms <= 0) return;
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    // ── Validation helper (not rate-limited — single batch call) ──────────

    /**
     * Quick check whether a ticker is recognised by Yahoo Finance.
     * Calls the batch quote endpoint for a single ticker (no profile fetch, no rate limiting).
     *
     * @return the company's short name if found, or empty if the ticker is unknown.
     */
    public Optional<String> validateTicker(String ticker) {
        try {
            sessionManager.refreshIfNeeded();
            String url = baseUrl + "/v7/finance/quote?symbols="
                    + URLEncoder.encode(ticker, StandardCharsets.UTF_8)
                    + "&crumb=" + URLEncoder.encode(sessionManager.getCrumb(), StandardCharsets.UTF_8);
            String body = executeGet(url);
            return responseParser.parseQuoteResponse(body).stream()
                    .filter(q -> q.symbol().equalsIgnoreCase(ticker))
                    .map(q -> q.shortName() != null ? q.shortName() : ticker)
                    .findFirst();
        } catch (Exception e) {
            log.warn("validateTicker failed for {}: {}", ticker, e.getMessage());
            return Optional.empty();
        }
    }

    // ── Static helpers ────────────────────────────────────────────────────

    private static Map<String, Double> buildSectorAvgBeta() {
        Map<String, Double> m = new LinkedHashMap<>();
        m.put("Technology",               1.20);
        m.put("Financials",               1.10);
        m.put("Healthcare",               0.85);
        m.put("Consumer Discretionary",   1.15);
        m.put("Consumer Staples",         0.65);
        m.put("Energy",                   0.90);
        m.put("Industrials",              1.05);
        m.put("Materials",                1.00);
        m.put("Real Estate",              0.80);
        m.put("Utilities",                0.45);
        m.put("Communication Services",   1.00);
        return m;
    }

    /** Simple wrapper for an HTTP response from the profile endpoint. */
    private record ProfileResponse(int status, String body) {
        boolean isOk() { return status == 200; }
    }
}
