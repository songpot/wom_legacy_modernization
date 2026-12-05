package com.cat.wom.worker;

import com.cat.wom.application.order.OrderDeliveryResult;
import com.cat.wom.application.order.OrderIntegrationService;
import com.cat.wom.application.order.RetryPolicy;
import com.cat.wom.application.port.OutboxRepository;
import com.cat.wom.domain.order.OutboxEvent;
import io.micrometer.core.instrument.MeterRegistry;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;

/**
 * Delivers one claimed event and records the outcome using the claim's fencing
 * token. If another worker reclaimed the event after this lease expired, the ack
 * is rejected and no stale state is written.
 */
@Component
public class OutboxDispatcher {

    private static final Logger log = LoggerFactory.getLogger(OutboxDispatcher.class);

    private final OutboxRepository outbox;
    private final OrderIntegrationService integration;
    private final TransactionTemplate transaction;
    private final RetryPolicy retryPolicy;
    private final MeterRegistry meters;

    public OutboxDispatcher(OutboxRepository outbox, OrderIntegrationService integration,
                            TransactionTemplate transaction, RetryPolicy retryPolicy, MeterRegistry meters) {
        this.outbox = outbox;
        this.integration = integration;
        this.transaction = transaction;
        this.retryPolicy = retryPolicy;
        this.meters = meters;
    }

    public void dispatch(OutboxEvent event) {
        long started = System.nanoTime();
        OrderDeliveryResult result;
        try {
            result = transaction.execute(status -> integration.deliver(event));
        } catch (RuntimeException unexpected) {
            // Order changes rolled back; the event stays claimed until its lease
            // expires, then another worker (or this one) retries it.
            log.warn("event {} delivery aborted: {}", event.eventId(), unexpected.getClass().getSimpleName());
            result = OrderDeliveryResult.retry("INTERNAL_ERROR", unexpected.getClass().getSimpleName(),
                    retryPolicy.nextAttemptAt(event.attempts(), Instant.now()), 0);
        }
        if (result == null) {
            result = OrderDeliveryResult.retry("EMPTY_RESULT", "the use case returned no result",
                    retryPolicy.nextAttemptAt(event.attempts(), Instant.now()), 0);
        }

        Instant now = Instant.now();
        boolean acked = acknowledge(event, result, now);
        if (!acked) {
            // Another worker owns the newer claim: drop the result on purpose.
            meters.counter("wom.outbox.stale_ack", "kind", result.kind().name()).increment();
            log.warn("event {} ack rejected: the claim is no longer owned by this worker", event.eventId());
        }
        meters.counter("wom.order.delivery", "kind", result.kind().name()).increment();
        if (result.kind() == OrderDeliveryResult.Kind.RETRY) {
            meters.counter("wom.outbox.retry_scheduled").increment();
        } else if (result.kind() == OrderDeliveryResult.Kind.MANUAL_REVIEW) {
            meters.counter("wom.order.unknown_outcome").increment();
        } else if (result.kind() == OrderDeliveryResult.Kind.BUSINESS_REJECTED) {
            meters.counter("wom.order.business_rejection").increment();
            meters.counter("wom.orders.failed").increment();
        } else if (result.kind() == OrderDeliveryResult.Kind.DELIVERED) {
            meters.counter("wom.orders.completed").increment();
        }
        meters.timer("wom.order.delivery.duration").record(java.time.Duration.ofMillis(
                Math.max(0, (System.nanoTime() - started) / 1_000_000)));
        log.info("event {} order {} -> {} ({} ms)", event.eventId(), event.aggregateId(),
                result.kind(), result.durationMillis());
    }

    private boolean acknowledge(OutboxEvent event, OrderDeliveryResult result, Instant now) {
        String outcome = result.kind() + (result.errorCode() == null ? "" : ":" + result.errorCode());
        return switch (result.kind()) {
            case DELIVERED, ALREADY_COMPLETED -> outbox.markPublished(event.eventId(), event.claimToken(),
                    now, outcome);
            case RETRY -> outbox.markRetry(event.eventId(), event.claimToken(), result.errorCode(), outcome,
                    result.nextAttemptAt() == null ? retryPolicy.nextAttemptAt(event.attempts(), now)
                            : result.nextAttemptAt(), now);
            case BUSINESS_REJECTED -> outbox.markTerminal(event.eventId(), event.claimToken(),
                    result.errorCode(), outcome, false, now);
            case MANUAL_REVIEW -> outbox.markTerminal(event.eventId(), event.claimToken(),
                    result.errorCode(), outcome, true, now);
        };
    }
}
