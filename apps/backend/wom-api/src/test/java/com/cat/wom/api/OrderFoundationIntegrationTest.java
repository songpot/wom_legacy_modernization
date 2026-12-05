package com.cat.wom.api;

import com.cat.wom.application.order.OrderLifecycleService;
import com.cat.wom.application.order.OrderSubmission;
import com.cat.wom.application.order.OrderSubmissionService;
import com.cat.wom.application.order.SubmitOrderCommand;
import com.cat.wom.application.port.OutboxRepository;
import com.cat.wom.domain.order.OutboxEvent;
import com.cat.wom.domain.order.Order;
import com.cat.wom.domain.order.OrderStatus;
import com.cat.wom.domain.order.TransitionTrigger;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Proves the order foundation and the outbox lease against a real PostgreSQL POC
 * database: order + items + steps + outbox commit together, the idempotency key
 * is unique, claims are single-writer, expired claims recover and a stale worker
 * cannot ack a reclaimed row.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class OrderFoundationIntegrationTest {

    private static final int MAX_ATTEMPTS = 5;

    @Autowired
    private OrderSubmissionService submissionService;

    @Autowired
    private OrderLifecycleService lifecycleService;

    @Autowired
    private OutboxRepository outbox;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private jakarta.persistence.EntityManager entityManager;

    private static SubmitOrderCommand command(String idempotencyKey) {
        return new SubmitOrderCommand("OM", "SUB", Order.CALL_TYPE_SYNCHRONOUS, idempotencyKey,
                UUID.randomUUID().toString(),
                List.of(new SubmitOrderCommand.Item("ACTIVATION", 100L,
                        List.of(new SubmitOrderCommand.Step(SubmitOrderCommand.TargetSystem.OCS, "SubActivation"),
                                new SubmitOrderCommand.Step(SubmitOrderCommand.TargetSystem.HLR, "HlrActivation")))));
    }

    private long eventIdOf(long orderId) {
        return jdbc.queryForObject("""
                select event_id from integration.outbox_events where aggregate_id = ? and event_type = 'ORDER_RECEIVED'
                """, Long.class, orderId);
    }

    @Test
    void storesOrderItemsStepsAndTheOutboxIntentTogether() {
        OrderSubmission submission = submissionService.submit(command("it-idem-1"));
        long orderId = submission.order().orderId();

        assertThat(submission.duplicate()).isFalse();
        assertThat(submission.order().status()).isEqualTo(OrderStatus.RECEIVED);
        assertThat(jdbc.queryForObject("select count(*) from integration.orders where order_id = ?",
                Long.class, orderId)).isEqualTo(1L);
        assertThat(jdbc.queryForObject("select count(*) from integration.order_items where order_id = ?",
                Long.class, orderId)).isEqualTo(1L);
        assertThat(jdbc.queryForObject("""
                select count(*) from integration.order_steps s
                join integration.order_items i on i.order_item_id = s.order_item_id
                where i.order_id = ?
                """, Long.class, orderId)).isEqualTo(2L);
        assertThat(jdbc.queryForObject("""
                select count(*) from integration.outbox_events
                where aggregate_type = 'ORDER' and aggregate_id = ? and status = 'PENDING'
                """, Long.class, orderId)).isEqualTo(1L);
    }

    @Test
    void aRepeatedIdempotencyKeyCannotCreateASecondOrder() {
        OrderSubmission first = submissionService.submit(command("it-idem-2"));
        OrderSubmission second = submissionService.submit(command("it-idem-2"));

        assertThat(second.duplicate()).isTrue();
        assertThat(second.order().orderId()).isEqualTo(first.order().orderId());
        assertThat(jdbc.queryForObject(
                "select count(*) from integration.orders where idempotency_key = 'it-idem-2'",
                Long.class)).isEqualTo(1L);
        assertThat(jdbc.queryForObject("""
                select count(*) from integration.outbox_events
                where aggregate_type = 'ORDER' and aggregate_id = ?
                """, Long.class, first.order().orderId())).isEqualTo(1L);
    }

    @Test
    void aDisallowedTransitionIsRejectedAndWritesNoHistory() {
        Order order = submissionService.submit(command("it-idem-3")).order();

        assertThatThrownBy(() -> lifecycleService.transition(order.orderId(), OrderStatus.COMPLETED,
                TransitionTrigger.SYSTEM, "test", "tester"))
                .hasMessageContaining("not allowed");

        assertThat(jdbc.queryForObject("select count(*) from integration.order_status_history where order_id = ?",
                Long.class, order.orderId())).isZero();
    }

    @Test
    void anAllowedTransitionWritesTheAppendOnlyHistory() {
        Order order = submissionService.submit(command("it-idem-4")).order();

        Order updated = lifecycleService.transition(order.orderId(), OrderStatus.VALIDATING,
                TransitionTrigger.SYSTEM, "VALIDATED", "system");

        assertThat(updated.status()).isEqualTo(OrderStatus.VALIDATING);
        assertThat(jdbc.queryForObject("""
                select to_status from integration.order_status_history where order_id = ? order by history_id desc limit 1
                """, String.class, order.orderId())).isEqualTo("VALIDATING");
        assertThat(jdbc.queryForObject("select status from integration.orders where order_id = ?",
                String.class, order.orderId())).isEqualTo("VALIDATING");
    }

    @Test
    void aClaimIsSingleWriterAndCarriesALeaseAndToken() {
        Order order = submissionService.submit(command("it-idem-5")).order();
        Instant now = Instant.now();

        List<OutboxEvent> claimed = outbox.claimDue("worker-a", 50, now, Duration.ofSeconds(60), MAX_ATTEMPTS);
        OutboxEvent mine = claimed.stream().filter(event -> event.aggregateId() == order.orderId())
                .findFirst().orElseThrow();

        assertThat(mine.status()).isEqualTo(OutboxEvent.Status.IN_PROGRESS);
        assertThat(mine.workerId()).isEqualTo("worker-a");
        assertThat(mine.claimToken()).isNotBlank();
        assertThat(mine.leaseUntil()).isAfter(now);
        assertThat(mine.attempts()).isEqualTo(1);

        List<OutboxEvent> otherWorker = outbox.claimDue("worker-b", 50, now.plusSeconds(1),
                Duration.ofSeconds(60), MAX_ATTEMPTS);
        assertThat(otherWorker).noneMatch(event -> event.eventId().equals(mine.eventId()));

        assertThat(outbox.markPublished(mine.eventId(), mine.claimToken(), Instant.now(), "DELIVERED")).isTrue();
        entityManager.flush();
        assertThat(jdbc.queryForObject("select status from integration.outbox_events where event_id = ?",
                String.class, mine.eventId())).isEqualTo("PUBLISHED");
    }

    @Test
    void anExpiredLeaseIsRecoveredAndTheStaleWorkerCannotAckTheNewClaim() {
        Order order = submissionService.submit(command("it-idem-6")).order();
        long eventId = eventIdOf(order.orderId());
        Instant now = Instant.now();

        OutboxEvent first = outbox.claimDue("worker-a", 50, now, Duration.ofSeconds(30), MAX_ATTEMPTS).stream()
                .filter(event -> event.eventId() == eventId).findFirst().orElseThrow();

        // Simulate a worker crash: the lease elapses without an ack.
        jdbc.update("update integration.outbox_events set lease_until = ? where event_id = ?",
                java.sql.Timestamp.from(now.minusSeconds(1)), eventId);
        entityManager.clear();

        int recovered = outbox.recoverExpiredClaims(now);
        assertThat(recovered).isGreaterThanOrEqualTo(1);
        assertThat(jdbc.queryForObject("select status from integration.outbox_events where event_id = ?",
                String.class, eventId)).isEqualTo("PENDING");

        OutboxEvent second = outbox.claimDue("worker-b", 50, now, Duration.ofSeconds(30), MAX_ATTEMPTS).stream()
                .filter(event -> event.eventId() == eventId).findFirst().orElseThrow();
        assertThat(second.claimToken()).isNotEqualTo(first.claimToken());
        assertThat(second.attempts()).isEqualTo(2);

        // The old worker's token is no longer valid.
        assertThat(outbox.markPublished(eventId, first.claimToken(), now, "DELIVERED")).isFalse();
        assertThat(outbox.markRetry(eventId, first.claimToken(), "TIMEOUT", "RETRY", now, now)).isFalse();
        assertThat(outbox.markPublished(eventId, second.claimToken(), now, "DELIVERED")).isTrue();
        entityManager.flush();
        assertThat(jdbc.queryForObject("select status from integration.outbox_events where event_id = ?",
                String.class, eventId)).isEqualTo("PUBLISHED");
    }

    @Test
    void aRetryReschedulesAndAPermanentFailureStaysVisible() {
        Order order = submissionService.submit(command("it-idem-7")).order();
        long eventId = eventIdOf(order.orderId());
        Instant now = Instant.now();

        OutboxEvent claimed = outbox.claimDue("worker-a", 50, now, Duration.ofSeconds(30), MAX_ATTEMPTS).stream()
                .filter(event -> event.eventId() == eventId).findFirst().orElseThrow();

        assertThat(outbox.markRetry(eventId, claimed.claimToken(), "TRANSPORT_ERROR", "RETRY",
                now.plusSeconds(30), now)).isTrue();
        entityManager.flush();
        assertThat(jdbc.queryForObject("""
                select status || '/' || last_error_code || '/' || last_outcome
                from integration.outbox_events where event_id = ?
                """, String.class, eventId)).isEqualTo("PENDING/TRANSPORT_ERROR/RETRY");

        OutboxEvent reclaimed = outbox.claimDue("worker-a", 50, now.plusSeconds(31), Duration.ofSeconds(30),
                MAX_ATTEMPTS).stream().filter(event -> event.eventId() == eventId).findFirst().orElseThrow();
        assertThat(outbox.markTerminal(eventId, reclaimed.claimToken(), "E1001", "BUSINESS_REJECTED",
                false, now)).isTrue();
        entityManager.flush();
        assertThat(jdbc.queryForObject("select status from integration.outbox_events where event_id = ?",
                String.class, eventId)).isEqualTo("FAILED");
    }

    @Test
    void exhaustedAttemptsMoveToReviewAndAreNeverDeleted() {
        Order order = submissionService.submit(command("it-idem-8")).order();
        long eventId = eventIdOf(order.orderId());
        jdbc.update("update integration.outbox_events set attempts = ? where event_id = ?", MAX_ATTEMPTS, eventId);
        entityManager.clear();

        int moved = outbox.moveExhaustedToReview(MAX_ATTEMPTS, Instant.now());
        assertThat(moved).isGreaterThanOrEqualTo(1);
        assertThat(jdbc.queryForObject("""
                select status || '/' || last_error_code from integration.outbox_events where event_id = ?
                """, String.class, eventId)).isEqualTo("REVIEW/MAX_ATTEMPTS");
        assertThat(jdbc.queryForObject(
                "select count(*) from integration.outbox_events where event_id = ?", Long.class,
                eventId)).isEqualTo(1L);
    }
}
