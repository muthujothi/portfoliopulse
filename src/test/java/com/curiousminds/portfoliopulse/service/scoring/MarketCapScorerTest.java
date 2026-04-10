package com.curiousminds.portfoliopulse.service.scoring;

import com.curiousminds.portfoliopulse.model.domain.EnrichedHolding;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Tag("unit")
class MarketCapScorerTest {

    private final MarketCapScorer scorer = new MarketCapScorer();

    @Test
    void exactIdealDistribution_shouldScore100() {
        List<EnrichedHolding> holdings = List.of(
                holding("Large", 0.60),
                holding("Mid",   0.30),
                holding("Small", 0.10));

        ScoreResult result = scorer.score(holdings);

        assertThat(result.score()).isEqualTo(100);
        assertThat(result.label()).isEqualTo("Well Balanced");
    }

    @Test
    void allLargeCap_shouldScore20() {
        List<EnrichedHolding> holdings = List.of(holding("Large", 1.0));

        ScoreResult result = scorer.score(holdings);

        // distance = |1.0-0.6|+|0-0.3|+|0-0.1| = 0.8 → score = max(0, 100-80) = 20
        assertThat(result.score()).isEqualTo(20);
    }

    @Test
    void allSmallCap_shouldScoreZero() {
        List<EnrichedHolding> holdings = List.of(holding("Small", 1.0));

        ScoreResult result = scorer.score(holdings);

        // distance = |0-0.6|+|0-0.3|+|1-0.1| = 1.8 → score = max(0, 100-180) = 0
        assertThat(result.score()).isEqualTo(0);
    }

    @Test
    void allMidCap_shouldScoreLow() {
        List<EnrichedHolding> holdings = List.of(holding("Mid", 1.0));

        ScoreResult result = scorer.score(holdings);

        // distance = |0-0.6|+|1-0.3|+|0-0.1| = 1.4 → score = max(0, 100-140) = 0
        assertThat(result.score()).isEqualTo(0);
    }

    @Test
    void noSmallCap_shouldRecommendSmallCapExposure() {
        List<EnrichedHolding> holdings = List.of(
                holding("Large", 0.70),
                holding("Mid",   0.30));

        ScoreResult result = scorer.score(holdings);

        // distance = |0.7-0.6|+|0.3-0.3|+|0-0.1| = 0.2 → score = 80
        assertThat(result.score()).isEqualTo(80);
        assertThat(result.recommendation()).containsIgnoringCase("small");
    }

    @Test
    void nearIdealWithin5Pct_shouldScore90OrAbove() {
        List<EnrichedHolding> holdings = List.of(
                holding("Large", 0.58),
                holding("Mid",   0.32),
                holding("Small", 0.10));

        ScoreResult result = scorer.score(holdings);

        // distance = 0.02+0.02+0 = 0.04 → score = 96
        assertThat(result.score()).isGreaterThanOrEqualTo(90);
    }

    // ── helpers ──────────────────────────────────────────────────────────

    private EnrichedHolding holding(String capCategory, double weight) {
        EnrichedHolding h = new EnrichedHolding();
        h.setTicker(capCategory.toUpperCase().substring(0, 1));
        h.setSector("Technology");
        h.setMarketCapCategory(capCategory);
        h.setWeight(BigDecimal.valueOf(weight));
        h.setValue(BigDecimal.valueOf(weight * 10000));
        h.setBeta(1.0);
        return h;
    }

    /** Multiple holdings of the same cap category — their weights will be summed by the scorer. */
    @SuppressWarnings("unused")
    private List<EnrichedHolding> multiHolding(String cap1, double w1, String cap2, double w2) {
        List<EnrichedHolding> list = new ArrayList<>();
        list.add(holding(cap1, w1));
        list.add(holding(cap2, w2));
        return list;
    }
}
