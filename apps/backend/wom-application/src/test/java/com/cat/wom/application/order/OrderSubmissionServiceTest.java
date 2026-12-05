package com.cat.wom.application.order;

import com.cat.wom.application.exception.ValidationException;
import com.cat.wom.application.port.OrderRepository;
import com.cat.wom.application.port.OutboxRepository;
import com.cat.wom.domain.order.IntegrationAttempt;
import com.cat.wom.domain.order.OrderStep;
import com.cat.wom.domain.order.OutboxEvent;
import com.cat.wom.domain.order.Order;
import com.cat.wom.domain.order.OrderStatus;
import com.cat.wom.domain.order.StepStatus;
import com.cat.wom.domain.shared.PageRequest;
import com.cat.wom.domain.shared.PageResult;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class OrderSubmissionServiceTest {

    private final InMemoryOrders orders = new InMemoryOrders();
    private final InMemoryOutbox outbox = new InMemoryOutbox();
    private final OrderSubmissionService service = new OrderSubmissionService(orders, outbox);

    private static SubmitOrderCommand command(String idempotencyKey) {
        return new SubmitOrderCommand("OM", "SUB", Order.CALL_TYPE_SYNCHRONOUS, idempotencyKey, "corr-1",
                List.of(new SubmitOrderCommand.Item("ACTIVATION", 100L,
                        List.of(new SubmitOrderCommand.Step(SubmitOrderCommand.TargetSystem.OCS,
                                        "SubActivation"),
                                new SubmitOrderCommand.Step(SubmitOrderCommand.TargetSystem.HLR,
                                        "HlrActivation")))));
    }

    @Test
    void recordsTheOrderWithItsItemsAndStepsAndOneOutboxIntent() {
        OrderSubmission submission = service.submit(command("idem-1"));

        assertThat(submission.duplicate()).isFalse();
        Order order = submission.order();
        assertThat(order.orderId()).isNotNull();
        assertThat(order.status()).isEqualTo(OrderStatus.RECEIVED);
        assertThat(order.items()).hasSize(1);
        assertThat(order.items().get(0).steps()).hasSize(2);
        assertThat(order.items().get(0).steps().get(0).operation()).isEqualTo("SubActivation");

        assertThat(outbox.events).hasSize(1);
        assertThat(outbox.events.get(0).eventType()).isEqualTo(OrderSubmissionService.EVENT_ORDER_RECEIVED);
        assertThat(outbox.events.get(0).aggregateId()).isEqualTo(order.orderId());
        // No external call happened: the campaign is only recorded.
        assertThat(orders.savedCount).isEqualTo(1);
    }

    @Test
    void duplicateIdempotencyKeyReturnsTheFirstOrderAndAppendsNothing() {
        OrderSubmission first = service.submit(command("idem-1"));
        OrderSubmission second = service.submit(command("idem-1"));

        assertThat(second.duplicate()).isTrue();
        assertThat(second.order().orderId()).isEqualTo(first.order().orderId());
        assertThat(outbox.events).hasSize(1);
    }

    @Test
    void rejectsAnOrderWithoutItems() {
        SubmitOrderCommand empty = new SubmitOrderCommand("OM", "SUB", Order.CALL_TYPE_SYNCHRONOUS, null, null,
                List.of());

        assertThatThrownBy(() -> service.submit(empty)).isInstanceOf(ValidationException.class);
    }

    @Test
    void rejectsAnItemWithoutIntegrationStep() {
        SubmitOrderCommand broken = new SubmitOrderCommand("OM", "SUB", Order.CALL_TYPE_SYNCHRONOUS, null, null,
                List.of(new SubmitOrderCommand.Item("ACTIVATION", 100L, List.of())));

        assertThatThrownBy(() -> service.submit(broken)).isInstanceOf(ValidationException.class)
                .hasMessageContaining("no integration step");
    }

    @Test
    void generatesACorrelationIdWhenTheCallerHasNone() {
        OrderSubmission submission = service.submit(command(null));

        assertThat(submission.order().idempotencyKey()).isNotBlank();
        assertThat(submission.order().correlationId()).isNotBlank();
    }

    private static final class InMemoryOrders implements OrderRepository {
        private final Map<Long, Order> byId = new LinkedHashMap<>();
        private final AtomicLong ids = new AtomicLong();
        private int savedCount;

        @Override
        public Order save(Order order) {
            savedCount += 1;
            long id = order.orderId() == null ? ids.incrementAndGet() : order.orderId();
            Order stored = new Order(id, order.correlationId(), order.idempotencyKey(), order.sourceSystem(),
                    order.businessCode(), order.callType(), order.status(), order.version(),
                    order.submittedAt(), order.updatedAt(), order.items());
            byId.put(id, stored);
            return stored;
        }

        @Override
        public Optional<Order> findById(long orderId) {
            return Optional.ofNullable(byId.get(orderId));
        }

        @Override
        public Optional<Order> findByIdempotencyKey(String idempotencyKey) {
            return byId.values().stream()
                    .filter(order -> order.idempotencyKey().equals(idempotencyKey))
                    .findFirst();
        }

        @Override
        public void updateStep(long orderStepId, StepStatus status, String errorCode, int attemptCount) {
            throw new UnsupportedOperationException();
        }

        @Override
        public List<OrderStep> findSteps(long orderId) {
            return List.of();
        }

        @Override
        public List<IntegrationAttempt> findAttempts(long orderId) {
            return List.of();
        }

        @Override
        public PageResult<Order> search(OrderRepository.OrderSearchCriteria criteria, PageRequest pageRequest) {
            return new PageResult<>(List.copyOf(byId.values()), byId.size(), pageRequest.page(),
                    pageRequest.size());
        }

        @Override
        public long countByStatus(OrderStatus status) {
            return byId.values().stream().filter(order -> order.status() == status).count();
        }
    }

    private static final class InMemoryOutbox implements OutboxRepository {
        private final List<OutboxEvent> events = new ArrayList<>();

        @Override
        public void append(OutboxEvent event) {
            events.add(event);
        }

        @Override
        public List<OutboxEvent> claimDue(String workerId, int limit, Instant now, Duration lease,
                                         int maxAttempts) {
            return List.of();
        }

        @Override
        public boolean markPublished(long eventId, String claimToken, Instant now, String outcome) {
            return false;
        }

        @Override
        public boolean markRetry(long eventId, String claimToken, String errorCode, String outcome,
                                 Instant nextAttemptAt, Instant now) {
            return false;
        }

        @Override
        public boolean markTerminal(long eventId, String claimToken, String errorCode, String outcome,
                                    boolean manualReview, Instant now) {
            return false;
        }

        @Override
        public int recoverExpiredClaims(Instant now) {
            return 0;
        }

        @Override
        public int moveExhaustedToReview(int maxAttempts, Instant now) {
            return 0;
        }

        @Override
        public long countByStatus(OutboxEvent.Status status) {
            return events.stream().filter(event -> event.status() == status).count();
        }

        @Override
        public long countExpiredLeases(Instant now) {
            return 0;
        }

        @Override
        public Map<String, Long> countByStatus() {
            return Map.of();
        }

        @Override
        public List<OutboxEvent> recent(int limit) {
            return events.stream().limit(limit).toList();
        }
    }
}
