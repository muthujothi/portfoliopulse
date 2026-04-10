package com.curiousminds.portfoliopulse.service;

import com.curiousminds.portfoliopulse.model.response.PortfolioAnalysisResponse;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory store for completed analysis results with a 10-minute TTL.
 */
@Component
public class ResultCache {

    private static final Duration TTL = Duration.ofMinutes(10);

    private record CacheEntry(PortfolioAnalysisResponse response, Instant storedAt) {
        boolean isExpired() {
            return Instant.now().isAfter(storedAt.plus(TTL));
        }
    }

    private final ConcurrentHashMap<String, CacheEntry> cache = new ConcurrentHashMap<>();

    public void put(String requestId, PortfolioAnalysisResponse response) {
        cache.put(requestId, new CacheEntry(response, Instant.now()));
    }

    public Optional<PortfolioAnalysisResponse> get(String requestId) {
        CacheEntry entry = cache.get(requestId);
        if (entry == null || entry.isExpired()) {
            if (entry != null) cache.remove(requestId);
            return Optional.empty();
        }
        return Optional.of(entry.response());
    }
}
