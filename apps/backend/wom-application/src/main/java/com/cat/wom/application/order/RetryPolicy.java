package com.cat.wom.application.order;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Technical retry configuration for the POC.
 *
 * <p>These numbers are NOT verified legacy business rules: they only bound how
 * often a transport failure is retried and how long a claim lease lives.
 */
public record RetryPolicy(
        Duration initialDelay,
        Duration maxDelay,
        double multiplier,
        int maxAttempts,
        double jitter) {

    public RetryPolicy {
        if (initialDelay == null || initialDelay.isNegative() || initialDelay.isZero()) {
            throw new IllegalArgumentException("initialDelay must be positive");
        }
        if (maxDelay == null || maxDelay.compareTo(initialDelay) < 0) {
            throw new IllegalArgumentException("maxDelay must be >= initialDelay");
        }
        if (multiplier < 1.0) {
            throw new IllegalArgumentException("multiplier must be >= 1.0");
        }
        if (maxAttempts < 1) {
            throw new IllegalArgumentException("maxAttempts must be >= 1");
        }
        if (jitter < 0 || jitter > 1) {
            throw new IllegalArgumentException("jitter must be between 0 and 1");
        }
    }

    /**
     * Delay before the next attempt. {@code attemptNumber} is the attempt that
     * just failed (1-based). Exponential growth is capped, then a bounded jitter
     * spreads concurrent retries.
     */
    public Duration delayFor(int attemptNumber) {
        int exponent = Math.max(0, attemptNumber - 1);
        double factor = Math.pow(multiplier, exponent);
        long base = (long) Math.min(maxDelay.toMillis(), initialDelay.toMillis() * factor);
        if (jitter == 0) {
            return Duration.ofMillis(base);
        }
        long spread = (long) (base * jitter);
        long offset = spread == 0 ? 0 : ThreadLocalRandom.current().nextLong(-spread, spread + 1);
        return Duration.ofMillis(Math.max(1, base + offset));
    }

    public Instant nextAttemptAt(int attemptNumber, Instant now) {
        return now.plus(delayFor(attemptNumber));
    }
}
