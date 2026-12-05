package com.cat.wom.infrastructure.config;

import com.cat.wom.application.order.RetryPolicy;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

/**
 * Technical retry settings for the POC. They are configuration, not verified
 * legacy business rules (documentation/14-reliable-order-processing/02-retry-policy.md).
 */
@Configuration
@EnableConfigurationProperties(RetryConfiguration.RetryProperties.class)
public class RetryConfiguration {

    @Bean
    public RetryPolicy retryPolicy(RetryProperties properties) {
        return new RetryPolicy(properties.getInitialDelay(), properties.getMaxDelay(),
                properties.getMultiplier(), properties.getMaxAttempts(), properties.getJitter());
    }

    @ConfigurationProperties("app.integration.retry")
    public static class RetryProperties {

        private Duration initialDelay = Duration.ofSeconds(2);
        private Duration maxDelay = Duration.ofMinutes(2);
        private double multiplier = 2.0;
        private int maxAttempts = 5;
        private double jitter = 0.2;

        public Duration getInitialDelay() {
            return initialDelay;
        }

        public void setInitialDelay(Duration initialDelay) {
            this.initialDelay = initialDelay;
        }

        public Duration getMaxDelay() {
            return maxDelay;
        }

        public void setMaxDelay(Duration maxDelay) {
            this.maxDelay = maxDelay;
        }

        public double getMultiplier() {
            return multiplier;
        }

        public void setMultiplier(double multiplier) {
            this.multiplier = multiplier;
        }

        public int getMaxAttempts() {
            return maxAttempts;
        }

        public void setMaxAttempts(int maxAttempts) {
            this.maxAttempts = maxAttempts;
        }

        public double getJitter() {
            return jitter;
        }

        public void setJitter(double jitter) {
            this.jitter = jitter;
        }
    }
}
