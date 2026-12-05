package com.cat.wom.worker;

import com.cat.wom.application.order.RetryPolicy;
import com.cat.wom.application.port.OutboxRepository;
import com.cat.wom.application.port.OrderRepository;
import com.cat.wom.domain.order.OutboxEvent;
import com.cat.wom.domain.order.OrderStatus;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.boot.health.contributor.Health;
import org.springframework.boot.health.contributor.HealthIndicator;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.time.Instant;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Worker wiring. The pool is bounded in both threads and queue, so a burst of due
 * events cannot grow memory without limit; the poller submits one batch at a time.
 */
@Configuration
@EnableScheduling
@EnableConfigurationProperties(WorkerProperties.class)
public class WorkerConfiguration {

    @Bean(destroyMethod = "shutdownNow")
    public ExecutorService workerExecutor(WorkerProperties properties) {
        properties.validate();
        int concurrency = properties.getConcurrency();
        AtomicInteger sequence = new AtomicInteger();
        return new ThreadPoolExecutor(concurrency, concurrency, 0L, TimeUnit.MILLISECONDS,
                new ArrayBlockingQueue<>(properties.getBatchSize()),
                runnable -> {
                    Thread thread = new Thread(runnable, "wom-outbox-" + sequence.incrementAndGet());
                    thread.setDaemon(false);
                    return thread;
                },
                new ThreadPoolExecutor.AbortPolicy());
    }

    @Bean
    public Gauge pendingOutboxGauge(MeterRegistry registry, OutboxRepository outbox) {
        return Gauge.builder("wom.outbox.pending", outbox,
                        repository -> repository.countByStatus(OutboxEvent.Status.PENDING))
                .description("Outbox events waiting to be delivered")
                .register(registry);
    }

    @Bean
    public Gauge reviewOutboxGauge(MeterRegistry registry, OutboxRepository outbox) {
        return Gauge.builder("wom.outbox.review", outbox,
                        repository -> repository.countByStatus(OutboxEvent.Status.REVIEW))
                .description("Outbox events waiting for a human")
                .register(registry);
    }

    @Bean
    public Gauge expiredLeaseGauge(MeterRegistry registry, OutboxRepository outbox) {
        return Gauge.builder("wom.outbox.expired_leases", outbox,
                        repository -> repository.countExpiredLeases(Instant.now()))
                .description("Claims whose lease already expired")
                .register(registry);
    }

    @Bean
    public Gauge waitingOrdersGauge(MeterRegistry registry, OrderRepository orders) {
        return Gauge.builder("wom.orders.waiting", orders,
                        repository -> repository.countByStatus(OrderStatus.WAITING_EXTERNAL))
                .description("Orders waiting for a technical retry")
                .register(registry);
    }

    @Bean
    public Gauge failedOrdersGauge(MeterRegistry registry, OrderRepository orders) {
        return Gauge.builder("wom.orders.failed.current", orders,
                        repository -> repository.countByStatus(OrderStatus.FAILED))
                .description("Orders with a business rejection or terminal failure")
                .register(registry);
    }

    @Bean
    public HealthIndicator workerHealthIndicator(OutboxWorker worker, WorkerProperties properties,
                                                 RetryPolicy retryPolicy) {
        long staleAfter = Math.max(properties.getPollIntervalMs() * 5, 15_000);
        return () -> {
            try {
                if (!worker.isHealthy(staleAfter)) {
                    return Health.down().withDetail("reason", "no successful poll cycle yet")
                            .withDetail("cycles", worker.cycles()).build();
                }
                return Health.up()
                        .withDetail("cycles", worker.cycles())
                        .withDetail("batchSize", properties.getBatchSize())
                        .withDetail("concurrency", properties.getConcurrency())
                        .withDetail("leaseSeconds", properties.getLeaseDuration().toSeconds())
                        .withDetail("maxAttempts", retryPolicy.maxAttempts())
                        .build();
            } catch (RuntimeException failure) {
                return Health.down().withDetail("error", failure.getClass().getSimpleName()).build();
            }
        };
    }
}
