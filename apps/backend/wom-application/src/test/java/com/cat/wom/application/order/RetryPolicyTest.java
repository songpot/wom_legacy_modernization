package com.cat.wom.application.order;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class RetryPolicyTest {

    private static final Instant NOW = Instant.parse("2026-12-05T10:00:00Z");

    @Test
    void delayGrowsExponentiallyAndIsCapped() {
        RetryPolicy policy = new RetryPolicy(Duration.ofSeconds(1), Duration.ofSeconds(4), 2.0, 5, 0);

        assertThat(policy.delayFor(1)).isEqualTo(Duration.ofSeconds(1));
        assertThat(policy.delayFor(2)).isEqualTo(Duration.ofSeconds(2));
        assertThat(policy.delayFor(3)).isEqualTo(Duration.ofSeconds(4));
        assertThat(policy.delayFor(10)).isEqualTo(Duration.ofSeconds(4));
    }

    @Test
    void nextAttemptIsRelativeToTheSuppliedClock() {
        RetryPolicy policy = new RetryPolicy(Duration.ofSeconds(2), Duration.ofSeconds(30), 3.0, 5, 0);

        assertThat(policy.nextAttemptAt(2, NOW)).isEqualTo(NOW.plusSeconds(6));
    }

    @Test
    void jitterStaysInsideTheConfiguredBand() {
        RetryPolicy policy = new RetryPolicy(Duration.ofMillis(1000), Duration.ofSeconds(10), 2.0, 5, 0.5);

        for (int round = 0; round < 100; round += 1) {
            Duration delay = policy.delayFor(3);
            assertThat(delay.toMillis()).isBetween(2000L, 6000L);
        }
    }

    @Test
    void invalidConfigurationIsRejected() {
        assertThatThrownBy(() -> new RetryPolicy(Duration.ZERO, Duration.ofSeconds(1), 2.0, 3, 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new RetryPolicy(Duration.ofSeconds(1), Duration.ofSeconds(2), 0.5, 3, 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new RetryPolicy(Duration.ofSeconds(1), Duration.ofSeconds(2), 2.0, 0, 0))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
