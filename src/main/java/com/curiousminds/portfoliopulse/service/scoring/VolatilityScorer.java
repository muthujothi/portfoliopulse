package com.curiousminds.portfoliopulse.service.scoring;

import com.curiousminds.portfoliopulse.model.domain.EnrichedHolding;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Stub implementation — Volatility (beta-weighted) scorer.
 * Full implementation coming in a future iteration.
 */
@Component
public class VolatilityScorer implements PortfolioScorer {

    @Override
    public ScoreResult score(List<EnrichedHolding> holdings) {
        return new ScoreResult(50, "Pending", "Volatility scoring (beta-weighted) will be available in a future update.");
    }
}
