package com.curiousminds.portfoliopulse.service.scoring;

import com.curiousminds.portfoliopulse.model.domain.EnrichedHolding;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Scores sector diversification using Shannon entropy.
 *
 * H = −Σ(p × log₂(p)) across sectors, where p = sector weight fraction.
 * Normalised against log₂(11) (11 GICS sectors = theoretical maximum).
 * Score = clamp(0, 100, round(100 × H / log₂(11)))
 */
@Component
public class SectorDiversificationScorer implements PortfolioScorer {

    private static final double MAX_ENTROPY = Math.log(11) / Math.log(2); // log₂(11) ≈ 3.459

    @Override
    public ScoreResult score(List<EnrichedHolding> holdings) {
        if (holdings.isEmpty()) {
            return new ScoreResult(0, "Very Low", "Add holdings across multiple sectors.");
        }

        // Aggregate sector weights (already normalised on the holding list)
        Map<String, Double> sectorWeights = aggregateSectorWeights(holdings);

        double entropy = sectorWeights.values().stream()
                .filter(w -> w > 0)
                .mapToDouble(w -> -w * (Math.log(w) / Math.log(2)))
                .sum();

        int score = (int) Math.max(0, Math.min(100, 100.0 * entropy / MAX_ENTROPY));
        String label = label(score);
        String recommendation = buildRecommendation(sectorWeights, score);
        return new ScoreResult(score, label, recommendation);
    }

    private Map<String, Double> aggregateSectorWeights(List<EnrichedHolding> holdings) {
        Map<String, Double> map = new LinkedHashMap<>();
        for (EnrichedHolding h : holdings) {
            String sector = h.isSectorIsUnknown() ? "Unknown" : h.getSector();
            map.merge(sector, h.getWeight().doubleValue(), Double::sum);
        }
        return map;
    }

    private String label(int score) {
        if (score >= 80) return "Excellent";
        if (score >= 60) return "Good";
        if (score >= 40) return "Moderate";
        if (score >= 20) return "Low";
        return "Very Low";
    }

    private String buildRecommendation(Map<String, Double> sectorWeights, int score) {
        // Find the dominant sector
        String dominant = sectorWeights.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse("Unknown");
        double dominantPct = sectorWeights.getOrDefault(dominant, 0.0) * 100;

        if (dominantPct > 40) {
            return String.format(
                    "%s represents %.0f%% of your portfolio. Aim to keep any single sector below 40%%.",
                    dominant, dominantPct);
        }
        if (sectorWeights.size() < 3) {
            return "Your portfolio spans fewer than 3 sectors. Consider diversifying into additional sectors.";
        }
        if (score < 40) {
            return "Sector concentration is high. Spread investments across more sectors to reduce risk.";
        }
        if (score >= 80) {
            return "Excellent sector diversification across your portfolio.";
        }
        return "Consider broadening into underrepresented sectors such as Utilities, Materials, or Real Estate.";
    }
}
