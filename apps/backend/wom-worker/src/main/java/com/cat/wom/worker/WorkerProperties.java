package com.cat.wom.worker;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/** Technical worker settings for the POC (not legacy business rules). */
@ConfigurationProperties("app.worker")
public class WorkerProperties {

    private boolean enabled = false;
    private int batchSize = 10;
    private int concurrency = 2;
    private long pollIntervalMs = 2000;
    private Duration leaseDuration = Duration.ofSeconds(60);
    private Duration shutdownTimeout = Duration.ofSeconds(20);
    private boolean recoveryEnabled = true;

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public int getBatchSize() {
        return batchSize;
    }

    public void setBatchSize(int batchSize) {
        this.batchSize = batchSize;
    }

    public int getConcurrency() {
        return concurrency;
    }

    public void setConcurrency(int concurrency) {
        this.concurrency = concurrency;
    }

    public long getPollIntervalMs() {
        return pollIntervalMs;
    }

    public void setPollIntervalMs(long pollIntervalMs) {
        this.pollIntervalMs = pollIntervalMs;
    }

    public Duration getLeaseDuration() {
        return leaseDuration;
    }

    public void setLeaseDuration(Duration leaseDuration) {
        this.leaseDuration = leaseDuration;
    }

    public Duration getShutdownTimeout() {
        return shutdownTimeout;
    }

    public void setShutdownTimeout(Duration shutdownTimeout) {
        this.shutdownTimeout = shutdownTimeout;
    }

    public boolean isRecoveryEnabled() {
        return recoveryEnabled;
    }

    public void setRecoveryEnabled(boolean recoveryEnabled) {
        this.recoveryEnabled = recoveryEnabled;
    }

    void validate() {
        if (batchSize < 1 || batchSize > 500) {
            throw new IllegalStateException("app.worker.batch-size must be between 1 and 500");
        }
        if (concurrency < 1 || concurrency > 100) {
            throw new IllegalStateException("app.worker.concurrency must be between 1 and 100");
        }
        if (pollIntervalMs < 100 || leaseDuration == null || leaseDuration.isZero() || leaseDuration.isNegative()
                || shutdownTimeout == null || shutdownTimeout.isZero() || shutdownTimeout.isNegative()) {
            throw new IllegalStateException("worker polling, lease, and shutdown durations must be positive");
        }
    }
}
