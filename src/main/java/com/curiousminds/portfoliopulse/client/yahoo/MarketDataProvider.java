package com.curiousminds.portfoliopulse.client.yahoo;

import com.curiousminds.portfoliopulse.model.domain.FetchResult;
import com.curiousminds.portfoliopulse.model.request.HoldingRequest;

import java.util.List;

public interface MarketDataProvider {

    /**
     * Fetches market data for all requested holdings.
     * Returns enriched holdings (with price, sector, beta, market cap) and
     * skipped holdings (with the reason they could not be enriched).
     */
    FetchResult fetchAll(List<HoldingRequest> holdings);
}
