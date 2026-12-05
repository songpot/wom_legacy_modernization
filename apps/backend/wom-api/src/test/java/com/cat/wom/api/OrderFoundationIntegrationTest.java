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

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Proves the V6 migration and the order foundation against a real PostgreSQL POC
 * database: order + items + steps + outbox commit together, the idempotency key
 * is unique, and the outbox claim is single-writer.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class OrderFoundationIntegrationTest {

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
    void anOutboxClaimMarksTheRowForOneWorkerOnly() {
        Order order = submissionService.submit(command("it-idem-5")).order();
        long pendingBefore = outbox.countByStatus(OutboxEvent.Status.PENDING);
        assertThat(pendingBefore).isPositive();

        List<OutboxEvent> claimed = outbox.claimDue(5, Instant.now());
        assertThat(claimed).isNotEmpty();
        assertThat(claimed).allSatisfy(event -> assertThat(event.status())
                .isEqualTo(OutboxEvent.Status.IN_PROGRESS));

        List<OutboxEvent> secondWorker = outbox.claimDue(5, Instant.now());
        assertThat(secondWorker).noneMatch(event ->
                claimed.stream().anyMatch(taken -> taken.eventId().equals(event.eventId())));

        long eventId = claimed.get(0).eventId();
        outbox.markPublished(eventId, Instant.now());
        // The adapter joins the test transaction; flush so the JDBC read sees its write
        // exactly as the production commit would.
        entityManager.flush();
        assertThat(jdbc.queryForObject("select status from integration.outbox_events where event_id = ?",
                String.class, eventId)).isEqualTo("PUBLISHED");
        assertThat(jdbc.queryForObject("""
                select count(*) from integration.outbox_events
                where aggregate_id = ? and status = 'PUBLISHED'
                """, Long.class, order.orderId())).isGreaterThanOrEqualTo(1L);
    }

    @Test
    void aFailedDeliveryIsKeptAndEventuallyMarkedFailed() {
        Order order = submissionService.submit(command("it-idem-6")).order();
        long eventId = jdbc.queryForObject("""
                select event_id from integration.outbox_events where aggregate_id = ? and event_type = 'ORDER_RECEIVED'
                """, Long.class, order.orderId());

        outbox.markFailed(eventId, "TRANSPORT_ERROR", Instant.now(), 1);
        entityManager.flush();

        assertThat(jdbc.queryForObject("""
                select status || '/' || attempts || '/' || last_error_code
                from integration.outbox_events where event_id = ?
                """, String.class, eventId)).isEqualTo("FAILED/1/TRANSPORT_ERROR");
    }
}
