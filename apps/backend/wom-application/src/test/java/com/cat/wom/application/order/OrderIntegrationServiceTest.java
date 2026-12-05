package com.cat.wom.application.order;

import com.cat.wom.application.integration.SoapCallRequest;
import com.cat.wom.application.integration.SoapCallResult;
import com.cat.wom.application.integration.SoapOperationClient;
import com.cat.wom.application.port.OrderAuditRepository;
import com.cat.wom.application.port.OrderRepository;
import com.cat.wom.domain.order.IntegrationAttempt;
import com.cat.wom.domain.order.Order;
import com.cat.wom.domain.order.OrderItem;
import com.cat.wom.domain.order.OrderStatus;
import com.cat.wom.domain.order.OrderStatusHistory;
import com.cat.wom.domain.order.OrderStep;
import com.cat.wom.domain.order.OutboxEvent;
import com.cat.wom.domain.order.StepStatus;
import com.cat.wom.domain.shared.PageRequest;
import com.cat.wom.domain.shared.PageResult;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class OrderIntegrationServiceTest {

    private static final Instant NOW = Instant.parse("2026-12-05T10:00:00Z");
    private static final RetryPolicy POLICY = new RetryPolicy(Duration.ofSeconds(1), Duration.ofSeconds(8),
            2.0, 3, 0);

    private final FakeOrders orders = new FakeOrders();
    private final FakeAudit audit = new FakeAudit();
    private final FakeSoap soap = new FakeSoap();
    private final OrderLifecycleService lifecycle = new OrderLifecycleService(orders, audit);
    private final OrderIntegrationService service = new OrderIntegrationService(orders, audit, lifecycle, soap,
            POLICY);

    private OutboxEvent eventFor(long orderId) {
        return new OutboxEvent(1L, "ORDER", orderId, "ORDER_RECEIVED", "{}", OutboxEvent.Status.IN_PROGRESS, 1,
                NOW, NOW, null, null, "token", "worker", NOW.plusSeconds(60), null);
    }

    @Test
    void aSuccessResponseCompletesTheOrderAndTheSteps() {
        Order order = orders.seed(OrderStatus.RECEIVED);
        soap.result = SoapCallResult.success(200, "0");

        OrderDeliveryResult result = service.deliver(eventFor(order.orderId()));

        assertThat(result.kind()).isEqualTo(OrderDeliveryResult.Kind.DELIVERED);
        assertThat(orders.byId.get(order.orderId()).status()).isEqualTo(OrderStatus.COMPLETED);
        assertThat(orders.byId.get(order.orderId()).items().get(0).steps())
                .allSatisfy(step -> assertThat(orders.stepStatus.get(step.orderStepId()))
                        .isEqualTo(StepStatus.SUCCEEDED));
        assertThat(audit.attempts).hasSize(1);
        assertThat(audit.attempts).allSatisfy(attempt ->
                assertThat(attempt.outcome()).isEqualTo(IntegrationAttempt.Outcome.SUCCEEDED));
        assertThat(audit.history).extracting(OrderStatusHistory::toStatus)
                .containsSubsequence(OrderStatus.VALIDATING, OrderStatus.ACCEPTED, OrderStatus.IN_PROGRESS,
                        OrderStatus.COMPLETED);
        assertThat(soap.lastRequest.idempotencyKey()).isEqualTo("wom-order-" + order.orderId() + "-step-"
                + order.items().getFirst().steps().getFirst().orderStepId());
    }

    @Test
    void aBusinessRejectionFailsTheOrderAndIsNotRetried() {
        Order order = orders.seed(OrderStatus.RECEIVED);
        soap.result = SoapCallResult.businessError(200, "E1001", "synthetic rejection");

        OrderDeliveryResult result = service.deliver(eventFor(order.orderId()));

        assertThat(result.kind()).isEqualTo(OrderDeliveryResult.Kind.BUSINESS_REJECTED);
        assertThat(result.errorCode()).isEqualTo("E1001");
        assertThat(orders.byId.get(order.orderId()).status()).isEqualTo(OrderStatus.FAILED);
        assertThat(orders.stepStatus.values()).containsExactly(StepStatus.FAILED);
    }

    @Test
    void aConnectTimeoutIsRetryableAndLeavesTheOrderWaiting() {
        Order order = orders.seed(OrderStatus.RECEIVED);
        soap.result = SoapCallResult.of(SoapCallResult.Outcome.CONNECT_TIMEOUT, "TIMEOUT");

        OrderDeliveryResult result = service.deliver(eventFor(order.orderId()));

        assertThat(result.kind()).isEqualTo(OrderDeliveryResult.Kind.RETRY);
        assertThat(result.nextAttemptAt()).isAfter(Instant.now().minusSeconds(1));
        assertThat(orders.byId.get(order.orderId()).status()).isEqualTo(OrderStatus.WAITING_EXTERNAL);
        assertThat(audit.attempts.get(0).outcome()).isEqualTo(IntegrationAttempt.Outcome.CONNECT_TIMEOUT);
    }

    @Test
    void anUnverifiedResponseIsSentToManualReviewAndNeverBecomesSuccess() {
        Order order = orders.seed(OrderStatus.RECEIVED);
        soap.result = SoapCallResult.of(SoapCallResult.Outcome.UNEXPECTED_STRUCTURE, "no result code");

        OrderDeliveryResult result = service.deliver(eventFor(order.orderId()));

        assertThat(result.kind()).isEqualTo(OrderDeliveryResult.Kind.MANUAL_REVIEW);
        assertThat(orders.byId.get(order.orderId()).status()).isEqualTo(OrderStatus.MANUAL_REVIEW);
        assertThat(soap.calls).isEqualTo(1);
    }

    @Test
    void aReadTimeoutIsAnUnknownOutcomeAndUsesTechnicalRetry() {
        Order order = orders.seed(OrderStatus.RECEIVED);
        soap.result = SoapCallResult.of(SoapCallResult.Outcome.READ_TIMEOUT, "TIMEOUT");

        OrderDeliveryResult result = service.deliver(eventFor(order.orderId()));

        assertThat(result.kind()).isEqualTo(OrderDeliveryResult.Kind.RETRY);
        assertThat(orders.byId.get(order.orderId()).status()).isEqualTo(OrderStatus.WAITING_EXTERNAL);
        assertThat(audit.attempts.getFirst().outcome()).isEqualTo(IntegrationAttempt.Outcome.READ_TIMEOUT);
    }

    @Test
    void aSoapFaultIsRecordedForManualReviewWithoutRetry() {
        Order order = orders.seed(OrderStatus.RECEIVED);
        soap.result = SoapCallResult.soapFault(500, "Server", "synthetic fault");

        OrderDeliveryResult result = service.deliver(eventFor(order.orderId()));

        assertThat(result.kind()).isEqualTo(OrderDeliveryResult.Kind.MANUAL_REVIEW);
        assertThat(orders.byId.get(order.orderId()).status()).isEqualTo(OrderStatus.MANUAL_REVIEW);
        assertThat(audit.attempts.getFirst().outcome()).isEqualTo(IntegrationAttempt.Outcome.SOAP_FAULT);
    }

    @Test
    void aCompletedOrderIsNotCalledAgainOnDuplicateDelivery() {
        Order order = orders.seed(OrderStatus.COMPLETED);

        OrderDeliveryResult result = service.deliver(eventFor(order.orderId()));

        assertThat(result.kind()).isEqualTo(OrderDeliveryResult.Kind.ALREADY_COMPLETED);
        assertThat(result.errorCode()).isEqualTo("DUPLICATE_SUPPRESSED");
        assertThat(soap.calls).isZero();
    }

    @Test
    void aWaitingOrderIsResumedAndCanBecomeCompleted() {
        Order order = orders.seed(OrderStatus.WAITING_EXTERNAL, StepStatus.WAITING_EXTERNAL);
        soap.result = SoapCallResult.success(200, "0");

        OrderDeliveryResult result = service.deliver(eventFor(order.orderId()));

        assertThat(result.kind()).isEqualTo(OrderDeliveryResult.Kind.DELIVERED);
        assertThat(orders.byId.get(order.orderId()).status()).isEqualTo(OrderStatus.COMPLETED);
    }

    private static final class FakeOrders implements OrderRepository {
        private final Map<Long, Order> byId = new HashMap<>();
        private final Map<Long, StepStatus> stepStatus = new HashMap<>();
        private long sequence = 0;

        Order seed(OrderStatus status) {
            return seed(status, StepStatus.PENDING);
        }

        Order seed(OrderStatus status, StepStatus stepStatusValue) {
            long orderId = ++sequence;
            OrderStep step = new OrderStep(100L + orderId, 1L, 1, "OCS", "SubActivation", stepStatusValue, 0,
                    null);
            OrderItem item = new OrderItem(orderId, orderId, "ACTIVATION", 100L, 1,
                    com.cat.wom.domain.order.ItemStatus.PENDING, null, List.of(step));
            Order order = new Order(orderId, "corr-" + orderId, "idem-" + orderId, "OM", "SUB", "S",
                    status, 0, NOW, NOW, List.of(item));
            byId.put(orderId, order);
            stepStatus.put(step.orderStepId(), stepStatusValue);
            return order;
        }

        @Override
        public Order save(Order order) {
            byId.put(order.orderId(), order);
            return order;
        }

        @Override
        public Optional<Order> findById(long orderId) {
            return Optional.ofNullable(byId.get(orderId));
        }

        @Override
        public Optional<Order> findByIdempotencyKey(String idempotencyKey) {
            return byId.values().stream().filter(order -> order.idempotencyKey().equals(idempotencyKey))
                    .findFirst();
        }

        @Override
        public void updateStep(long orderStepId, StepStatus status, String errorCode, int attemptCount) {
            stepStatus.put(orderStepId, status);
        }

        @Override
        public List<OrderStep> findSteps(long orderId) {
            return byId.get(orderId).items().stream().flatMap(item -> item.steps().stream())
                    .map(step -> new OrderStep(step.orderStepId(), step.orderItemId(), step.sequence(),
                            step.targetSystem(), step.operation(), stepStatus.get(step.orderStepId()),
                            step.attemptCount(), step.lastErrorCode()))
                    .toList();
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

    private static final class FakeAudit implements OrderAuditRepository {
        private final List<OrderStatusHistory> history = new ArrayList<>();
        private final List<IntegrationAttempt> attempts = new ArrayList<>();

        @Override
        public void appendHistory(OrderStatusHistory entry) {
            history.add(entry);
        }

        @Override
        public IntegrationAttempt appendAttempt(IntegrationAttempt attempt) {
            attempts.add(attempt);
            return attempt;
        }

        @Override
        public long countAttempts(long orderStepId) {
            return attempts.stream().filter(attempt -> attempt.orderStepId() == orderStepId).count();
        }
    }

    private static final class FakeSoap implements SoapOperationClient {
        private SoapCallResult result = SoapCallResult.success(200, "0");
        private int calls;
        private SoapCallRequest lastRequest;

        @Override
        public SoapCallResult call(SoapCallRequest request) {
            calls += 1;
            lastRequest = request;
            return result;
        }
    }
}
