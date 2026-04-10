package com.curiousminds.portfoliopulse.service.scoring;

import com.curiousminds.portfoliopulse.model.domain.EnrichedHolding;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Stub implementation — Benchmark Similarity scorer (cosine similarity on sector vectors).
 * Full implementation coming in a future iteration.
 */
@Component
public class BenchmarkSimilarityScorer implements PortfolioScorer {

    @Override
    public ScoreResult score(List<EnrichedHolding> holdings) {
        return new ScoreResult(50, "Pending", "Benchmark similarity scoring (cosine similarity) will be available in a future update.");
    }
}
