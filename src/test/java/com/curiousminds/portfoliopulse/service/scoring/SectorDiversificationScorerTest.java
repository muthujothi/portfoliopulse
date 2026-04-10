package com.curiousminds.portfoliopulse.service.scoring;

import com.curiousminds.portfoliopulse.model.domain.EnrichedHolding;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("unit")
class SectorDiversificationScorerTest {

    private final SectorDiversificationScorer scorer = new SectorDiversificationScorer();

    private static final String[] ALL_SECTORS = {
        "Technology", "Healthcare", "Financials", "Consumer Discretionary",
        "Consumer Staples", "Energy", "Industrials", "Materials", "Real Estate",
        "Utilities", "Communication Services"
    };

    @Test
    void allInOneSector_shouldScoreZero() {
        List<EnrichedHolding> holdings = List.of(holding("Technology", 1.0));

        ScoreResult result = scorer.score(holdings);

        assertThat(result.score()).isEqualTo(0);
        assertThat(result.label()).isEqualTo("Very Low");
    }

    @Test
    void equalAcrossAll11Sectors_shouldScore100() {
        List<EnrichedHolding> holdings = new ArrayList<>();
        double weight = 1.0 / ALL_SECTORS.length;
        for (String sector : ALL_SECTORS) {
            holdings.add(holding(sector, weight));
        }

        ScoreResult result = scorer.score(holdings);

        assertThat(result.score()).isEqualTo(100);
        assertThat(result.label()).isEqualTo("Excellent");
    }

    @Test
    void twoEqualSectors_shouldBeMidRange() {
        List<EnrichedHolding> holdings = List.of(
                holding("Technology", 0.5),
                holding("Financials", 0.5));

        ScoreResult result = scorer.score(holdings);

        // H = log₂(2)=1, normalised = 1/log₂(11) ≈ 0.289 → score ≈ 28
        assertThat(result.score()).isBetween(20, 40);
    }

    @Test
    void sectorOver40Pct_shouldCallItOutInRecommendation() {
        // Technology at 62% → dominant
        List<EnrichedHolding> holdings = List.of(
                holding("Technology", 0.62),
                holding("Financials", 0.20),
                holding("Healthcare", 0.18));

        ScoreResult result = scorer.score(holdings);

        assertThat(result.recommendation()).containsIgnoringCase("Technology");
        assertThat(result.recommendation()).containsIgnoringCase("40%");
    }

    @Test
    void unknownSectorHoldings_shouldNotThrow() {
        List<EnrichedHolding> holdings = new ArrayList<>();
        holdings.add(unknownSectorHolding("XX1", 0.5));
        holdings.add(holding("Technology", 0.5));

        ScoreResult result = scorer.score(holdings);

        assertThat(result.score()).isGreaterThanOrEqualTo(0);
        assertThat(result.score()).isLessThanOrEqualTo(100);
    }

    @Test
    void singleHolding_shouldScoreZero() {
        List<EnrichedHolding> holdings = List.of(holding("Technology", 1.0));

        ScoreResult result = scorer.score(holdings);

        assertThat(result.score()).isEqualTo(0);
    }

    // ── helpers ──────────────────────────────────────────────────────────

    private EnrichedHolding holding(String sector, double weight) {
        EnrichedHolding h = new EnrichedHolding();
        h.setTicker(sector.substring(0, 2).toUpperCase());
        h.setSector(sector);
        h.setSectorIsUnknown(false);
        h.setWeight(BigDecimal.valueOf(weight));
        h.setValue(BigDecimal.valueOf(weight * 10000));
        h.setMarketCapCategory("Large");
        h.setBeta(1.0);
        return h;
    }

    private EnrichedHolding unknownSectorHolding(String ticker, double weight) {
        EnrichedHolding h = new EnrichedHolding();
        h.setTicker(ticker);
        h.setSector("Unknown");
        h.setSectorIsUnknown(true);
        h.setWeight(BigDecimal.valueOf(weight));
        h.setValue(BigDecimal.valueOf(weight * 10000));
        h.setMarketCapCategory("Mid");
        h.setBeta(1.0);
        return h;
    }
}
