package com.curiousminds.portfoliopulse.client.yahoo;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@Tag("unit")
class YahooRateLimiterTest {

    // Use 0ms jitter so tests run fast
    private final YahooRateLimiter rateLimiter = new YahooRateLimiter(0, 0);

    @Test
    void executeThrottled_successfulTask_returnsResult() throws Exception {
        String result = rateLimiter.executeThrottled(() -> "hello");
        assertThat(result).isEqualTo("hello");
    }

    @Test
    void executeThrottled_taskThrowsException_semaphoreStillReleased() {
        assertThatThrownBy(() ->
            rateLimiter.executeThrottled(() -> { throw new RuntimeException("boom"); })
        ).isInstanceOf(RuntimeException.class).hasMessage("boom");

        // Semaphore must be released — next call should not block/deadlock
        AtomicBoolean executed = new AtomicBoolean(false);
        org.awaitility.Awaitility.await()
            .atMost(2, java.util.concurrent.TimeUnit.SECONDS)
            .untilAsserted(() -> {
                try {
                    rateLimiter.executeThrottled(() -> { executed.set(true); return null; });
                } catch (Exception ignored) {}
                assertThat(executed.get()).isTrue();
            });
    }

    @Test
    void executeThrottled_multipleSequentialTasks_allComplete() throws Exception {
        List<Integer> results = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            final int val = i;
            results.add(rateLimiter.executeThrottled(() -> val));
        }
        assertThat(results).containsExactly(0, 1, 2);
    }

    @Test
    void computeJitter_zeroRange_returnsMin() {
        YahooRateLimiter limiter = new YahooRateLimiter(500, 500);
        assertThat(limiter.computeJitter()).isEqualTo(500);
    }

    @Test
    void computeJitter_validRange_returnsValueInRange() {
        YahooRateLimiter limiter = new YahooRateLimiter(1000, 3000);
        for (int i = 0; i < 50; i++) {
            int jitter = limiter.computeJitter();
            assertThat(jitter).isBetween(1000, 3000);
        }
    }
}
