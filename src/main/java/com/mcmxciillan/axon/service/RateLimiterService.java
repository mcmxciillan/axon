package com.mcmxciillan.axon.service;

import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

import org.springframework.stereotype.Service;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.ConsumptionProbe;

@Service
public class RateLimiterService {
    private final ConcurrentMap<String, Bucket> buckets = new ConcurrentHashMap<>();

    public boolean tryConsume(String key, long tokens, long capacity, Duration per) {
        Bucket b = buckets.computeIfAbsent(key, _ -> Bucket.builder()
                .addLimit(Bandwidth.builder().capacity(capacity).refillIntervally(capacity, per).build())
                .build());
        return b.tryConsume(tokens);
    }

    public Result consume(String key, long tokens, long capacity, Duration per) {
        Bucket b = buckets.computeIfAbsent(key, _ -> Bucket.builder()
                .addLimit(Bandwidth.builder().capacity(capacity).refillIntervally(capacity, per).build())
                .build());
        ConsumptionProbe probe = b.tryConsumeAndReturnRemaining(tokens);
        if (probe.isConsumed()) {
            return new Result(true, probe.getRemainingTokens(), 0);
        }
        long seconds = java.util.concurrent.TimeUnit.NANOSECONDS.toSeconds(probe.getNanosToWaitForRefill());
        return new Result(false, 0, seconds);
    }

    /**
     * Test-only helper to reset all buckets. Safe to call in tests to avoid
     * cross-test interference when using a shared application context.
     */
    public void clearAll() {
        buckets.clear();
    }

    public static class Result {
        private final boolean allowed;
        private final long remaining;
        private final long retryAfterSeconds;

        public Result(boolean allowed, long remaining, long retryAfterSeconds) {
            this.allowed = allowed;
            this.remaining = remaining;
            this.retryAfterSeconds = retryAfterSeconds;
        }

        public boolean isAllowed() {
            return allowed;
        }

        public long getRemaining() {
            return remaining;
        }

        public long getRetryAfterSeconds() {
            return retryAfterSeconds;
        }
    }
}
