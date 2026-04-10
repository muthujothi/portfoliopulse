package com.curiousminds.portfoliopulse.service.scoring;

import com.curiousminds.portfoliopulse.model.domain.EnrichedHolding;

import java.util.List;

public interface PortfolioScorer {
    ScoreResult score(List<EnrichedHolding> holdings);
}
