package com.curiousminds.portfoliopulse.service.scoring;

import com.curiousminds.portfoliopulse.fixtures.TestFixtures;
import com.curiousminds.portfoliopulse.model.domain.EnrichedHolding;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("unit")
class ConcentrationRiskScorerTest {

    private final ConcentrationRiskScorer scorer = new ConcentrationRiskScorer();

    @Test
    void singleStock_shouldScore10OrBelow() {
        List<EnrichedHolding> holdings = TestFixtures.singleStockPortfolio();

        ScoreResult result = scorer.score(holdings);

        assertThat(result.score()).isLessThanOrEqualTo(10);
        assertThat(result.label()).isEqualTo("Highly Concentrated");
    }

    @Test
    void tenEqualStocks_shouldScore90OrAbove() {
        List<EnrichedHolding> holdings = buildEqualWeightPortfolio(10);

        ScoreResult result = scorer.score(holdings);

        assertThat(result.score()).isGreaterThanOrEqualTo(90);
        assertThat(result.label()).isEqualTo("Well Diversified");
    }

    @Test
    void fiftyEqualStocks_shouldScore98OrAbove() {
        List<EnrichedHolding> holdings = buildEqualWeightPortfolio(50);

        ScoreResult result = scorer.score(holdings);

        assertThat(result.score()).isGreaterThanOrEqualTo(98);
    }

    @Test
    void topHoldingExactlyAt20Pct_shouldNotRecommendReduction() {
        // All 5 holdings equally at 20% — top holding is at the threshold, not above it
        List<EnrichedHolding> holdings = buildEqualWeightPortfolio(5);

        ScoreResult result = scorer.score(holdings);

        // scorer fires only when topPct > 20, not at exactly 20
        assertThat(result.recommendation()).doesNotContain("below 20%");
    }

    @Test
    void topHoldingJustOver20Pct_shouldRecommendReduction() {
        List<EnrichedHolding> holdings = buildWithWeights(0.50, 0.25, 0.25);

        ScoreResult result = scorer.score(holdings);

        assertThat(result.recommendation()).containsIgnoringCase("TICK0");
        assertThat(result.recommendation()).contains("20%");
    }

    @Test
    void twoEqualStocks_shouldBeConcentratedRange() {
        List<EnrichedHolding> holdings = buildEqualWeightPortfolio(2);

        ScoreResult result = scorer.score(holdings);

        // HHI = 2*(0.5²) = 0.5 → score = 100*(1-0.5)/0.99 ≈ 50
        assertThat(result.score()).isBetween(45, 60);
    }

    @Test
    void concentratedThreeStockPortfolio_shouldBeInConcentratedRange() {
        // weights: [0.5, 0.25, 0.25] → HHI = 0.375
        List<EnrichedHolding> holdings = buildWithWeights(0.50, 0.25, 0.25);

        ScoreResult result = scorer.score(holdings);

        // score = 100*(1-0.375)/0.99 ≈ 63
        assertThat(result.score()).isBetween(50, 70);
        assertThat(result.label()).isEqualTo("Moderately Concentrated");
    }

    // ── helpers ──────────────────────────────────────────────────────────

    private List<EnrichedHolding> buildEqualWeightPortfolio(int n) {
        List<EnrichedHolding> holdings = new ArrayList<>();
        BigDecimal weight = BigDecimal.ONE.divide(BigDecimal.valueOf(n), 6, java.math.RoundingMode.HALF_UP);
        for (int i = 0; i < n; i++) {
            EnrichedHolding h = new EnrichedHolding();
            h.setTicker("TICK" + i);
            h.setWeight(weight);
            h.setSector("Technology");
            h.setMarketCapCategory("Large");
            h.setBeta(1.0);
            h.setValue(new BigDecimal("1000.00"));
            holdings.add(h);
        }
        return holdings;
    }

    private List<EnrichedHolding> buildWithWeights(double... weights) {
        List<EnrichedHolding> holdings = new ArrayList<>();
        for (int i = 0; i < weights.length; i++) {
            EnrichedHolding h = new EnrichedHolding();
            h.setTicker("TICK" + i);
            h.setWeight(BigDecimal.valueOf(weights[i]));
            h.setSector("Technology");
            h.setMarketCapCategory("Large");
            h.setBeta(1.0);
            h.setValue(BigDecimal.valueOf(weights[i] * 10000));
            holdings.add(h);
        }
        return holdings;
    }
}
