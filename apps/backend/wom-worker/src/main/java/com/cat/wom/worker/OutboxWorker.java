package com.cat.wom.worker;

import com.cat.wom.application.order.RetryPolicy;
import com.cat.wom.application.port.OutboxRepository;
import com.cat.wom.domain.order.OutboxEvent;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;
import java.util.UUID;

/**
 * Polls the outbox, claims a bounded batch, and processes it with a bounded pool.
 *
 * <p>Concurrency is per process. Multiple worker containers are safe because the
 * claim is a single {@code FOR UPDATE SKIP LOCKED} statement, and every worker
 * recovers expired leases at the start of a cycle.
 */
@Component
public class OutboxWorker {

    private static final Logger log = LoggerFactory.getLogger(OutboxWorker.class);

    private final WorkerProperties properties;
    private final OutboxRepository outbox;
    private final OutboxDispatcher dispatcher;
    private final RetryPolicy retryPolicy;
    private final ExecutorService executor;
    private final MeterRegistry meters;

    private final AtomicBoolean cycleRunning = new AtomicBoolean(false);
    private final AtomicBoolean shuttingDown = new AtomicBoolean(false);
    private final AtomicLong lastCycleEpochMillis = new AtomicLong(0);
    private final AtomicLong cycles = new AtomicLong();
    // Container PIDs commonly all equal 1; UUID makes the persisted owner unique.
    private final String workerId = "wom-worker-" + UUID.randomUUID();

    public OutboxWorker(WorkerProperties properties, OutboxRepository outbox, OutboxDispatcher dispatcher,
                        RetryPolicy retryPolicy, ExecutorService workerExecutor, MeterRegistry meters) {
        this.properties = properties;
        this.outbox = outbox;
        this.dispatcher = dispatcher;
        this.retryPolicy = retryPolicy;
        this.executor = workerExecutor;
        this.meters = meters;
    }

    @Scheduled(fixedDelayString = "${app.worker.poll-interval-ms:2000}",
            initialDelayString = "${app.worker.initial-delay-ms:3000}")
    public void poll() {
        if (!properties.isEnabled() || shuttingDown.get()) {
            return;
        }
        if (!cycleRunning.compareAndSet(false, true)) {
            // A slow cycle must not stack new ones: this is the backpressure guard.
            return;
        }
        try {
            runCycle();
            lastCycleEpochMillis.set(System.currentTimeMillis());
            cycles.incrementAndGet();
        } catch (RuntimeException failure) {
            log.warn("worker cycle failed: {}", failure.getClass().getSimpleName());
        } finally {
            cycleRunning.set(false);
        }
    }

    void runCycle() {
        Instant now = Instant.now();
        if (properties.isRecoveryEnabled()) {
            int recovered = outbox.recoverExpiredClaims(now);
            if (recovered > 0) {
                log.info("recovered {} expired outbox lease(s)", recovered);
                meters.counter("wom.outbox.lease_recovered").increment(recovered);
            }
        }
        int toReview = outbox.moveExhaustedToReview(retryPolicy.maxAttempts(), now);
        if (toReview > 0) {
            meters.counter("wom.outbox.max_attempts").increment(toReview);
            log.warn("{} outbox event(s) moved to REVIEW after max attempts", toReview);
        }

        // Do not lease work that will sit queued while earlier calls consume the
        // full lease. A later poll claims the next bounded batch.
        int claimLimit = Math.min(properties.getBatchSize(), properties.getConcurrency());
        List<OutboxEvent> batch = outbox.claimDue(workerId, claimLimit, now,
                properties.getLeaseDuration(), retryPolicy.maxAttempts());
        if (batch.isEmpty()) {
            return;
        }
        meters.counter("wom.outbox.claimed").increment(batch.size());

        List<Future<?>> futures = new ArrayList<>(batch.size());
        for (OutboxEvent event : batch) {
            futures.add(executor.submit(() -> dispatcher.dispatch(event)));
        }
        for (Future<?> future : futures) {
            try {
                future.get(Math.max(1, properties.getLeaseDuration().toSeconds()), TimeUnit.SECONDS);
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                return;
            } catch (Exception failed) {
                // One bad record must not stop the rest of the batch.
                log.warn("batch item did not finish: {}", failed.getClass().getSimpleName());
            }
        }
    }

    public boolean isHealthy(long staleAfterMillis) {
        if (!properties.isEnabled()) {
            return true;
        }
        long last = lastCycleEpochMillis.get();
        return last > 0 && System.currentTimeMillis() - last <= staleAfterMillis;
    }

    public long cycles() {
        return cycles.get();
    }

    @PreDestroy
    public void shutdown() {
        shuttingDown.set(true);
        executor.shutdown();
        try {
            if (!executor.awaitTermination(properties.getShutdownTimeout().toMillis(), TimeUnit.MILLISECONDS)) {
                executor.shutdownNow();
            }
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            executor.shutdownNow();
        }
        log.info("worker stopped after {} cycle(s)", cycles.get());
    }
}
