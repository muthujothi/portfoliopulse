package com.curiousminds.portfoliopulse.service.scoring;

import com.curiousminds.portfoliopulse.model.domain.EnrichedHolding;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;

/**
 * Scores concentration risk using the Herfindahl-Hirschman Index (HHI).
 *
 * HHI = Σ(weight²), ranging from ~0 (many equal stocks) to 1.0 (single stock).
 * Score = clamp(0, 100, round(100 × (1 − HHI) / 0.99))
 * — 0.99 normalises against the worst case (1 stock → HHI=1) vs best (100 equal → HHI=0.01).
 */
@Component
public class ConcentrationRiskScorer implements PortfolioScorer {

    @Override
    public ScoreResult score(List<EnrichedHolding> holdings) {
        if (holdings.isEmpty()) {
            return new ScoreResult(0, "Highly Concentrated", "Add more holdings to diversify.");
        }

        double hhi = holdings.stream()
                .mapToDouble(h -> {
                    double w = h.getWeight().doubleValue();
                    return w * w;
                })
                .sum();

        int score = (int) Math.max(0, Math.min(100, 100.0 * (1.0 - hhi) / 0.99));

        String label = label(score);
        String recommendation = buildRecommendation(holdings, score, hhi);
        return new ScoreResult(score, label, recommendation);
    }

    private String label(int score) {
        if (score >= 90) return "Well Diversified";
        if (score >= 70) return "Fairly Diversified";
        if (score >= 50) return "Moderately Concentrated";
        if (score >= 30) return "Concentrated";
        return "Highly Concentrated";
    }

    private String buildRecommendation(List<EnrichedHolding> holdings, int score, double hhi) {
        EnrichedHolding top = holdings.stream()
                .max(Comparator.comparing(h -> h.getWeight().doubleValue()))
                .orElseThrow();

        double topPct = top.getWeight().doubleValue() * 100;

        if (topPct > 20.0) {
            return String.format(
                    "%s makes up %.0f%% of your portfolio. Consider reducing it below 20%% to lower concentration risk.",
                    top.getTicker(), topPct);
        }
        if (score < 50) {
            return "Your portfolio is highly concentrated. Spread holdings across more stocks and sectors.";
        }
        if (score < 70) {
            return "Consider adding more holdings to reduce concentration.";
        }
        return "Concentration risk is well managed.";
    }
}
