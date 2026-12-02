package com.aurora.ledger.auth;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Thread-safe in-memory rate limiter to mitigate credential brute-forcing and denial-of-service.
 */
public final class RateLimiter {

    private final int maxAttempts;
    private final long windowSeconds;
    private final Map<String, AttemptRecord> attempts;

    public RateLimiter() {
        this(5, 300); // 5 attempts per 5 minutes
    }

    public RateLimiter(int maxAttempts, long windowSeconds) {
        this.maxAttempts = maxAttempts > 0 ? maxAttempts : 5;
        this.windowSeconds = windowSeconds > 0 ? windowSeconds : 300;
        this.attempts = new ConcurrentHashMap<>();
    }

    /**
     * Checks if the key (e.g. client IP or identifier) is currently rate-limited.
     *
     * @param key identifier for the caller
     * @return {@code true} if caller is blocked, {@code false} otherwise
     */
    public boolean isBlocked(String key) {
        if (key == null || key.isEmpty()) {
            return false;
        }
        AttemptRecord record = attempts.get(key);
        if (record == null) {
            return false;
        }

        Instant now = Instant.now();
        if (now.isAfter(record.windowStart.plusSeconds(windowSeconds))) {
            attempts.remove(key);
            return false;
        }

        return record.failureCount >= maxAttempts;
    }

    /**
     * Records a failed attempt for the given key.
     */
    public void recordFailure(String key) {
        if (key == null || key.isEmpty()) {
            return;
        }
        Instant now = Instant.now();
        attempts.compute(key, (k, existing) -> {
            if (existing == null || now.isAfter(existing.windowStart.plusSeconds(windowSeconds))) {
                return new AttemptRecord(now, 1);
            } else {
                return new AttemptRecord(existing.windowStart, existing.failureCount + 1);
            }
        });
    }

    /**
     * Clears failed attempt tracking upon successful authentication.
     */
    public void reset(String key) {
        if (key != null) {
            attempts.remove(key);
        }
    }

    private static final class AttemptRecord {
        private final Instant windowStart;
        private final int failureCount;

        private AttemptRecord(Instant windowStart, int failureCount) {
            this.windowStart = windowStart;
            this.failureCount = failureCount;
        }
    }
}
