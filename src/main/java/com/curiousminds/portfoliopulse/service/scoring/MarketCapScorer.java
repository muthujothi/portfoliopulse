package com.curiousminds.portfoliopulse.service.scoring;

import com.curiousminds.portfoliopulse.model.domain.EnrichedHolding;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Scores market-cap distribution using Manhattan distance from the ideal 60/30/10 split.
 *
 * Ideal: Large=60%, Mid=30%, Small=10%.
 * Distance = |L−0.60| + |M−0.30| + |S−0.10|  (ranges 0 to ~1.8).
 * Score    = clamp(0, 100, round(100 − 100 × distance))
 */
@Component
public class MarketCapScorer implements PortfolioScorer {

    private static final double IDEAL_LARGE = 0.60;
    private static final double IDEAL_MID   = 0.30;
    private static final double IDEAL_SMALL = 0.10;

    @Override
    public ScoreResult score(List<EnrichedHolding> holdings) {
        if (holdings.isEmpty()) {
            return new ScoreResult(0, "Highly Unbalanced", "Add holdings to evaluate market-cap distribution.");
        }

        double large = 0, mid = 0, small = 0;
        for (EnrichedHolding h : holdings) {
            double w = h.getWeight().doubleValue();
            switch (h.getMarketCapCategory()) {
                case "Large" -> large += w;
                case "Mid"   -> mid   += w;
                default      -> small += w;
            }
        }

        double distance = Math.abs(large - IDEAL_LARGE)
                        + Math.abs(mid   - IDEAL_MID)
                        + Math.abs(small - IDEAL_SMALL);

        int score = (int) Math.max(0, Math.min(100, 100 - 100 * distance));
        String label = label(score);
        String recommendation = buildRecommendation(large, mid, small, score);
        return new ScoreResult(score, label, recommendation);
    }

    private String label(int score) {
        if (score >= 80) return "Well Balanced";
        if (score >= 60) return "Moderately Balanced";
        if (score >= 40) return "Unbalanced";
        return "Highly Unbalanced";
    }

    private String buildRecommendation(double large, double mid, double small, int score) {
        if (small < 0.05 && score < 90) {
            return String.format(
                    "Your portfolio has %.0f%% small-cap exposure. Target ~10%% to match a balanced benchmark.",
                    small * 100);
        }
        if (large > 0.80) {
            return String.format(
                    "%.0f%% of your portfolio is large-cap. Consider adding mid and small-cap stocks for better balance.",
                    large * 100);
        }
        if (mid < 0.10) {
            return "Mid-cap exposure is low. Adding mid-cap stocks can improve risk-adjusted returns.";
        }
        if (score >= 80) {
            return "Market-cap distribution is well balanced across large, mid, and small caps.";
        }
        return "Aim for approximately 60% large-cap, 30% mid-cap, and 10% small-cap exposure.";
    }
}
