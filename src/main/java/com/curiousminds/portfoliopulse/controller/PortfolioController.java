package com.curiousminds.portfoliopulse.controller;

import com.curiousminds.portfoliopulse.client.yahoo.YahooFinanceClient;
import com.curiousminds.portfoliopulse.model.domain.FetchResult;
import com.curiousminds.portfoliopulse.model.request.HoldingRequest;
import com.curiousminds.portfoliopulse.model.request.PortfolioRequest;
import com.curiousminds.portfoliopulse.model.response.PortfolioAnalysisResponse;
import com.curiousminds.portfoliopulse.service.PortfolioAnalysisService;
import com.curiousminds.portfoliopulse.service.ProgressTracker;
import com.curiousminds.portfoliopulse.service.ResultCache;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/portfolio")
public class PortfolioController {

    private final PortfolioAnalysisService analysisService;
    private final ProgressTracker progressTracker;
    private final ResultCache resultCache;
    private final YahooFinanceClient yahooFinanceClient;

    public PortfolioController(
            PortfolioAnalysisService analysisService,
            ProgressTracker progressTracker,
            ResultCache resultCache,
            YahooFinanceClient yahooFinanceClient) {
        this.analysisService = analysisService;
        this.progressTracker = progressTracker;
        this.resultCache = resultCache;
        this.yahooFinanceClient = yahooFinanceClient;
    }

    /**
     * POST /api/portfolio/analyze
     * Validates the request, then submits an async analysis job.
     * Returns 202 Accepted with the requestId immediately.
     */
    @PostMapping("/analyze")
    public ResponseEntity<Map<String, Object>> analyze(
            @RequestBody @Valid PortfolioRequest request) {

        List<HoldingRequest> holdings = request.getHoldings();

        // Validate max holdings
        if (holdings.size() > 100) {
            return ResponseEntity.badRequest().body(error(
                    "Portfolio exceeds the maximum of 100 holdings. Got: " + holdings.size()));
        }

        // Validate no duplicate tickers
        Set<String> tickers = new LinkedHashSet<>();
        for (HoldingRequest h : holdings) {
            if (!tickers.add(h.getTicker())) {
                return ResponseEntity.badRequest().body(error(
                        "Duplicate ticker: " + h.getTicker()));
            }
        }

        // Validate single market (no US+India mix)
        String marketError = validateMarket(holdings);
        if (marketError != null) {
            return ResponseEntity.badRequest().body(error(marketError));
        }

        String requestId = analysisService.submitAnalysis(request);
        return ResponseEntity.accepted().body(Map.of("requestId", requestId));
    }

    /**
     * GET /api/portfolio/progress/{requestId}
     * SSE stream that emits progress events until the analysis completes.
     */
    @GetMapping("/progress/{requestId}")
    public SseEmitter progress(@PathVariable String requestId) {
        return progressTracker.createEmitter(requestId);
    }

    /**
     * GET /api/portfolio/result/{requestId}
     * Returns the completed analysis result. Returns 404 if not found or expired (TTL 10 min).
     */
    @GetMapping("/result/{requestId}")
    public ResponseEntity<PortfolioAnalysisResponse> result(@PathVariable String requestId) {
        return resultCache.get(requestId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * GET /api/portfolio/validate-ticker?ticker=AAPL
     * Checks whether a ticker is recognised by Yahoo Finance.
     * Used for real-time validation while the user fills the portfolio form.
     */
    @GetMapping("/validate-ticker")
    public ResponseEntity<Map<String, Object>> validateTicker(@RequestParam String ticker) {
        Optional<String> companyName = yahooFinanceClient.validateTicker(ticker.trim().toUpperCase());
        if (companyName.isEmpty()) {
            return ResponseEntity.ok(Map.of("valid", false));
        }
        return ResponseEntity.ok(Map.of("valid", true, "companyName", companyName.get()));
    }

    // ── Helpers ───────────────────────────────────────────────────────────

    private String validateMarket(List<HoldingRequest> holdings) {
        long indiaTickers = holdings.stream()
                .filter(h -> h.getTicker().endsWith(".NS") || h.getTicker().endsWith(".BO"))
                .count();
        long usTickers = holdings.size() - indiaTickers;

        if (indiaTickers > 0 && usTickers > 0) {
            String indiaList = holdings.stream()
                    .filter(h -> h.getTicker().endsWith(".NS") || h.getTicker().endsWith(".BO"))
                    .map(HoldingRequest::getTicker)
                    .collect(Collectors.joining(", "));
            return "Mixed-market portfolios are not supported. India tickers detected: " + indiaList
                   + ". Please use a single market (all US or all India).";
        }
        return null;
    }

    private Map<String, Object> error(String message) {
        return Map.of("error", message);
    }
}
