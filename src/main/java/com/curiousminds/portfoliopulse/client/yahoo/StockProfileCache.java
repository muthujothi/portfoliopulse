package com.curiousminds.portfoliopulse.client.yahoo;

import com.curiousminds.portfoliopulse.client.yahoo.dto.ProfileData;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory cache for stock sector and beta profiles.
 * Entries expire after 24 hours (TTL).
 * Thread-safe via ConcurrentHashMap.
 */
@Component
public class StockProfileCache {

    private static final Duration TTL = Duration.ofHours(24);

    private record CacheEntry(ProfileData data, Instant storedAt) {
        boolean isExpired() {
            return Instant.now().isAfter(storedAt.plus(TTL));
        }
    }

    private final ConcurrentHashMap<String, CacheEntry> cache = new ConcurrentHashMap<>();

    public Optional<ProfileData> get(String ticker) {
        CacheEntry entry = cache.get(ticker.toUpperCase());
        if (entry == null || entry.isExpired()) {
            if (entry != null) cache.remove(ticker.toUpperCase());
            return Optional.empty();
        }
        return Optional.of(entry.data());
    }

    public void put(String ticker, ProfileData data) {
        cache.put(ticker.toUpperCase(), new CacheEntry(data, Instant.now()));
    }

    /** Returns the number of non-expired entries currently in the cache. */
    public int size() {
        return (int) cache.values().stream().filter(e -> !e.isExpired()).count();
    }

    /** Removes all entries (useful for testing). */
    public void clear() {
        cache.clear();
    }
}
