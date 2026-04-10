package com.curiousminds.portfoliopulse.service;

import com.curiousminds.portfoliopulse.client.yahoo.MarketDataProvider;
import com.curiousminds.portfoliopulse.model.domain.EnrichedHolding;
import com.curiousminds.portfoliopulse.model.domain.FetchResult;
import com.curiousminds.portfoliopulse.model.domain.SectorWeight;
import com.curiousminds.portfoliopulse.model.domain.SkippedHolding;
import com.curiousminds.portfoliopulse.model.request.HoldingRequest;
import com.curiousminds.portfoliopulse.model.request.PortfolioRequest;
import com.curiousminds.portfoliopulse.model.response.*;
import com.curiousminds.portfoliopulse.service.scoring.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.concurrent.ExecutorService;
import java.util.stream.Collectors;

@Service
public class PortfolioAnalysisService {

    private static final Logger log = LoggerFactory.getLogger(PortfolioAnalysisService.class);

    private final MarketDataProvider marketDataProvider;
    private final ConcentrationRiskScorer concentrationScorer;
    private final SectorDiversificationScorer sectorScorer;
    private final MarketCapScorer marketCapScorer;
    private final VolatilityScorer volatilityScorer;
    private final BenchmarkSimilarityScorer benchmarkScorer;
    private final ProgressTracker progressTracker;
    private final ResultCache resultCache;
    private final ExecutorService analysisExecutor;

    public PortfolioAnalysisService(
            MarketDataProvider marketDataProvider,
            ConcentrationRiskScorer concentrationScorer,
            SectorDiversificationScorer sectorScorer,
            MarketCapScorer marketCapScorer,
            VolatilityScorer volatilityScorer,
            BenchmarkSimilarityScorer benchmarkScorer,
            ProgressTracker progressTracker,
            ResultCache resultCache,
            @Qualifier("analysisExecutor") ExecutorService analysisExecutor) {
        this.marketDataProvider = marketDataProvider;
        this.concentrationScorer = concentrationScorer;
        this.sectorScorer = sectorScorer;
        this.marketCapScorer = marketCapScorer;
        this.volatilityScorer = volatilityScorer;
        this.benchmarkScorer = benchmarkScorer;
        this.progressTracker = progressTracker;
        this.resultCache = resultCache;
        this.analysisExecutor = analysisExecutor;
    }

    /**
     * Submits a portfolio for async analysis.
     *
     * @return requestId — the client uses this to subscribe to SSE progress and fetch the result.
     */
    public String submitAnalysis(PortfolioRequest request) {
        String requestId = UUID.randomUUID().toString();
        log.info("Submitted analysis requestId={} holdings={}", requestId, request.getHoldings().size());
        analysisExecutor.submit(() -> runAnalysis(requestId, request));
        return requestId;
    }

    // ── Private analysis pipeline ─────────────────────────────────────────

    private void runAnalysis(String requestId, PortfolioRequest request) {
        List<HoldingRequest> holdings = request.getHoldings();
        int total = holdings.size();

        try {
            // Phase 1: Fetch market data
            progressTracker.emit(requestId, new ProgressEvent("FETCHING", 0, total, "Fetching market data..."));
            log.info("[{}] Fetching market data for {} holdings", requestId, total);

            FetchResult fetchResult = marketDataProvider.fetchAll(holdings);

            List<EnrichedHolding> enriched = fetchResult.enrichedHoldings();
            List<SkippedHolding> skipped = fetchResult.skippedHoldings();

            if (enriched.isEmpty()) {
                progressTracker.error(requestId, "No valid holdings could be fetched. Check your tickers.");
                return;
            }

            // Normalise weights
            normaliseWeights(enriched);

            // Phase 2: Score
            progressTracker.emit(requestId, new ProgressEvent("SCORING", total, total, "Scoring portfolio..."));
            log.info("[{}] Scoring {} enriched holdings ({} skipped)", requestId, enriched.size(), skipped.size());

            ScoreResult concentration = concentrationScorer.score(enriched);
            ScoreResult sector        = sectorScorer.score(enriched);
            ScoreResult marketCap     = marketCapScorer.score(enriched);
            ScoreResult volatility    = volatilityScorer.score(enriched);
            ScoreResult benchmark     = benchmarkScorer.score(enriched);

            int overallScore = (concentration.score() + sector.score() + marketCap.score()
                              + volatility.score() + benchmark.score()) / 5;
            String overallLabel = overallLabel(overallScore);

            // Build response
            PortfolioAnalysisResponse response = buildResponse(
                    requestId, enriched, skipped,
                    concentration, sector, marketCap, volatility, benchmark,
                    overallScore, overallLabel);

            resultCache.put(requestId, response);
            progressTracker.complete(requestId);
            log.info("[{}] Analysis complete. overallScore={}", requestId, overallScore);

        } catch (Exception e) {
            log.error("[{}] Analysis failed: {}", requestId, e.getMessage(), e);
            progressTracker.error(requestId, "Analysis failed: " + e.getMessage());
        }
    }

    // ── Response builders ─────────────────────────────────────────────────

    private PortfolioAnalysisResponse buildResponse(
            String requestId,
            List<EnrichedHolding> enriched,
            List<SkippedHolding> skipped,
            ScoreResult concentration, ScoreResult sector,
            ScoreResult marketCap, ScoreResult volatility, ScoreResult benchmark,
            int overallScore, String overallLabel) {

        BigDecimal totalValue = enriched.stream()
                .map(EnrichedHolding::getValue)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        String currency = enriched.get(0).getCurrency();

        PortfolioAnalysisResponse response = new PortfolioAnalysisResponse();
        response.setRequestId(requestId);
        response.setTotalValue(totalValue);
        response.setCurrency(currency);
        response.setOverallScore(overallScore);
        response.setOverallLabel(overallLabel);
        response.setHoldings(enriched.stream().map(this::toHoldingResponse).toList());
        response.setSkippedHoldings(skipped);
        response.setWarnings(buildWarnings(skipped));
        response.setSubScores(buildSubScores(concentration, sector, marketCap, volatility, benchmark));
        response.setSectorAllocation(buildSectorAllocation(enriched));
        response.setBenchmarkComparison(null); // populated by BenchmarkSimilarityScorer in a future iteration
        return response;
    }

    private Map<String, SubScoreResponse> buildSubScores(
            ScoreResult concentration, ScoreResult sector,
            ScoreResult marketCap, ScoreResult volatility, ScoreResult benchmark) {
        Map<String, SubScoreResponse> map = new LinkedHashMap<>();
        map.put("concentration",    SubScoreResponse.of(concentration.score(), concentration.label(), concentration.recommendation()));
        map.put("sectorDiversity",  SubScoreResponse.of(sector.score(),        sector.label(),        sector.recommendation()));
        map.put("marketCap",        SubScoreResponse.of(marketCap.score(),     marketCap.label(),     marketCap.recommendation()));
        map.put("volatility",       SubScoreResponse.of(volatility.score(),    volatility.label(),    volatility.recommendation()));
        map.put("benchmarkMatch",   SubScoreResponse.of(benchmark.score(),     benchmark.label(),     benchmark.recommendation()));
        return map;
    }

    private List<SectorWeight> buildSectorAllocation(List<EnrichedHolding> enriched) {
        Map<String, BigDecimal[]> sectorMap = new LinkedHashMap<>();
        for (EnrichedHolding h : enriched) {
            String sector = h.isSectorIsUnknown() ? "Unknown" : h.getSector();
            sectorMap.computeIfAbsent(sector, k -> new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO});
            sectorMap.get(sector)[0] = sectorMap.get(sector)[0].add(h.getWeight());
            sectorMap.get(sector)[1] = sectorMap.get(sector)[1].add(h.getValue());
        }
        return sectorMap.entrySet().stream()
                .map(e -> new SectorWeight(e.getKey(), e.getValue()[0], e.getValue()[1]))
                .sorted(Comparator.comparing(sw -> sw.weight().negate()))
                .collect(Collectors.toList());
    }

    private HoldingResponse toHoldingResponse(EnrichedHolding h) {
        HoldingResponse r = new HoldingResponse();
        r.setTicker(h.getTicker());
        r.setCompanyName(h.getCompanyName());
        r.setSector(h.getSector());
        r.setMarketCapCategory(h.getMarketCapCategory());
        r.setPrice(h.getPrice());
        r.setCurrency(h.getCurrency());
        r.setUnits(h.getUnits());
        r.setValue(h.getValue());
        r.setWeight(h.getWeight());
        r.setBeta(h.getBeta());
        r.setBetaIsFallback(h.isBetaIsFallback());
        return r;
    }

    private List<String> buildWarnings(List<SkippedHolding> skipped) {
        if (skipped.isEmpty()) return List.of();
        List<String> warnings = new ArrayList<>();
        warnings.add(String.format(
                "%d ticker(s) could not be fetched and were excluded from scoring: %s",
                skipped.size(),
                skipped.stream().map(SkippedHolding::ticker).collect(Collectors.joining(", "))));
        return warnings;
    }

    // ── Utilities ─────────────────────────────────────────────────────────

    private void normaliseWeights(List<EnrichedHolding> holdings) {
        BigDecimal total = holdings.stream()
                .map(EnrichedHolding::getValue)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        if (total.compareTo(BigDecimal.ZERO) == 0) return;
        for (EnrichedHolding h : holdings) {
            h.setWeight(h.getValue().divide(total, 6, RoundingMode.HALF_UP));
        }
    }

    private String overallLabel(int score) {
        if (score >= 80) return "Low Risk";
        if (score >= 60) return "Moderate Risk";
        if (score >= 40) return "Elevated Risk";
        return "High Risk";
    }
}
