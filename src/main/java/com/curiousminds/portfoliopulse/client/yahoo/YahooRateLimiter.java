package com.curiousminds.portfoliopulse.client.yahoo;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Random;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.Callable;

@Component
public class YahooRateLimiter {

    private final Semaphore semaphore = new Semaphore(1);
    private final int jitterMinMs;
    private final int jitterMaxMs;
    private final Random random = new Random();

    public YahooRateLimiter(
            @Value("${app.yahoo.jitter-min-ms:1000}") int jitterMinMs,
            @Value("${app.yahoo.jitter-max-ms:3000}") int jitterMaxMs) {
        this.jitterMinMs = jitterMinMs;
        this.jitterMaxMs = jitterMaxMs;
    }

    /**
     * Executes the given task under rate limiting.
     * Acquires the semaphore before executing, then schedules a delayed release
     * with random jitter to enforce the 1 req/sec + jitter policy.
     * The semaphore is ALWAYS released even if the task throws.
     */
    public <T> T executeThrottled(Callable<T> task) throws Exception {
        semaphore.acquire();
        try {
            return task.call();
        } finally {
            int delay = computeJitter();
            CompletableFuture.delayedExecutor(delay, TimeUnit.MILLISECONDS)
                    .execute(semaphore::release);
        }
    }

    int computeJitter() {
        if (jitterMaxMs <= jitterMinMs) return jitterMinMs;
        return jitterMinMs + random.nextInt(jitterMaxMs - jitterMinMs);
    }
}
