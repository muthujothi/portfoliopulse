package com.curiousminds.portfoliopulse.model.domain;

import java.util.List;

public record FetchResult(
    List<EnrichedHolding> enrichedHoldings,
    List<SkippedHolding> skippedHoldings
) {
    public boolean hasSkippedHoldings() {
        return !skippedHoldings.isEmpty();
    }
}
