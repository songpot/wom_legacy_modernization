package com.cat.wom.application.order;

import com.cat.wom.application.integration.SoapCallRequest;
import com.cat.wom.application.integration.SoapCallResult;
import com.cat.wom.application.integration.SoapOperationClient;
import com.cat.wom.application.port.OrderAuditRepository;
import com.cat.wom.application.port.OrderRepository;
import com.cat.wom.domain.order.IntegrationAttempt;
import com.cat.wom.domain.order.Order;
import com.cat.wom.domain.order.OrderStatus;
import com.cat.wom.domain.order.OrderStep;
import com.cat.wom.domain.order.OutboxEvent;
import com.cat.wom.domain.order.StepStatus;
import com.cat.wom.domain.order.TransitionTrigger;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

/**
 * Technical POC flow from a claimed outbox event to one order outcome.
 *
 * <p>This is NOT an approved legacy provisioning sequence: only the operations
 * configured on the order steps are invoked, and an unverified or business
 * rejection never becomes success. The order state machine decides which
 * transition is legal; when it does not allow the outcome the order is left for
 * a human instead of forcing a state.
 */
@Service
public class OrderIntegrationService {

    private static final Logger log = LoggerFactory.getLogger(OrderIntegrationService.class);

    private final OrderRepository orders;
    private final OrderAuditRepository audit;
    private final OrderLifecycleService lifecycle;
    private final SoapOperationClient soap;
    private final RetryPolicy retryPolicy;

    public OrderIntegrationService(OrderRepository orders, OrderAuditRepository audit,
                                   OrderLifecycleService lifecycle, SoapOperationClient soap,
                                   RetryPolicy retryPolicy) {
        this.orders = orders;
        this.audit = audit;
        this.lifecycle = lifecycle;
        this.soap = soap;
        this.retryPolicy = retryPolicy;
    }

    @Transactional
    public OrderDeliveryResult deliver(OutboxEvent event) {
        long started = System.nanoTime();
        if (!"ORDER".equals(event.aggregateType())) {
            return OrderDeliveryResult.manualReview("UNSUPPORTED_AGGREGATE",
                    "no processor for aggregate " + event.aggregateType(), elapsed(started));
        }
        Order order = orders.findById(event.aggregateId()).orElse(null);
        if (order == null) {
            return OrderDeliveryResult.manualReview("ORDER_NOT_FOUND",
                    "aggregate " + event.aggregateId() + " does not exist", elapsed(started));
        }
        if (order.status() == OrderStatus.COMPLETED) {
            // A duplicate delivery must not call the remote system again.
            return OrderDeliveryResult.alreadyCompleted(elapsed(started));
        }
        if (order.status().isTerminal()) {
            return OrderDeliveryResult.manualReview("ORDER_TERMINAL",
                    "order is " + order.status() + " and will not be retried", elapsed(started));
        }
        if (order.status().requiresOperator()) {
            return OrderDeliveryResult.manualReview("OPERATOR_REQUIRED",
                    "order is " + order.status() + "; automation is stopped", elapsed(started));
        }

        String previousCorrelationId = MDC.get("correlationId");
        MDC.put("correlationId", order.correlationId());
        try {
            order = prepare(order);
            List<OrderStep> steps = orders.findSteps(order.orderId());
            if (steps.isEmpty()) {
                return OrderDeliveryResult.manualReview("NO_STEPS", "the order has no integration step",
                        elapsed(started));
            }

            for (OrderStep step : steps) {
                if (step.status() == StepStatus.SUCCEEDED || step.status() == StepStatus.SKIPPED) {
                    continue;
                }
                long soapStarted = System.nanoTime();
                SoapCallResult result = soap.call(new SoapCallRequest(step.operation(), step.operation(),
                        order.correlationId(), List.of(), "wom-order-" + order.orderId()
                        + "-step-" + step.orderStepId()));
                log.info("order {} step {} SOAP outcome {} ({} ms)", order.orderId(), step.orderStepId(),
                        result.outcome(), (System.nanoTime() - soapStarted) / 1_000_000);
                recordAttempt(step, order, result);

                if (result.outcome() == SoapCallResult.Outcome.SUCCESS) {
                    orders.updateStep(step.orderStepId(), StepStatus.SUCCEEDED, null,
                            step.attemptCount() + 1);
                    continue;
                }
                return fail(order, step, result, started);
            }

            lifecycle.transition(order.orderId(), OrderStatus.COMPLETED, TransitionTrigger.SYSTEM,
                    "MOCK_PIPELINE_COMPLETED", "worker");
            return OrderDeliveryResult.delivered(elapsed(started));
        } finally {
            if (previousCorrelationId == null) {
                MDC.remove("correlationId");
            } else {
                MDC.put("correlationId", previousCorrelationId);
            }
        }
    }

    private Order prepare(Order order) {
        Order current = order;
        if (current.status() == OrderStatus.RECEIVED) {
            current = lifecycle.transition(current.orderId(), OrderStatus.VALIDATING,
                    TransitionTrigger.SYSTEM, "WORKER_VALIDATED", "worker");
        }
        if (current.status() == OrderStatus.VALIDATING) {
            current = lifecycle.transition(current.orderId(), OrderStatus.ACCEPTED,
                    TransitionTrigger.SYSTEM, "WORKER_ACCEPTED", "worker");
        }
        if (current.status() == OrderStatus.WAITING_EXTERNAL || current.status() == OrderStatus.ACCEPTED) {
            current = lifecycle.transition(current.orderId(), OrderStatus.IN_PROGRESS,
                    TransitionTrigger.SYSTEM, "WORKER_DISPATCH", "worker");
        }
        return current;
    }

    private OrderDeliveryResult fail(Order order, OrderStep step, SoapCallResult result, long started) {
        OrderDeliveryResult.Kind kind = OrderDeliveryResult.classify(result);
        String code = result.errorCode();
        int attemptCount = step.attemptCount() + 1;

        switch (kind) {
            case BUSINESS_REJECTED -> {
                orders.updateStep(step.orderStepId(), StepStatus.FAILED, code, attemptCount);
                lifecycle.transition(order.orderId(), OrderStatus.FAILED, TransitionTrigger.SYSTEM,
                        "MOCK_BUSINESS_REJECTION", "worker");
                return OrderDeliveryResult.businessRejected(code, result.faultMessage(), elapsed(started));
            }
            case RETRY -> {
                orders.updateStep(step.orderStepId(), StepStatus.WAITING_EXTERNAL, code, attemptCount);
                lifecycle.transition(order.orderId(), OrderStatus.WAITING_EXTERNAL, TransitionTrigger.SYSTEM,
                        "RETRY_SCHEDULED", "worker");
                return OrderDeliveryResult.retry(code, result.faultMessage(),
                        retryPolicy.nextAttemptAt(attemptCount, Instant.now()), elapsed(started));
            }
            default -> {
                orders.updateStep(step.orderStepId(), StepStatus.FAILED, code, attemptCount);
                lifecycle.transition(order.orderId(), OrderStatus.MANUAL_REVIEW, TransitionTrigger.SYSTEM,
                        "MANUAL_REVIEW_REQUIRED", "worker");
                return OrderDeliveryResult.manualReview(code, result.faultMessage(), elapsed(started));
            }
        }
    }

    private void recordAttempt(OrderStep step, Order order, SoapCallResult result) {
        int attemptNo = (int) audit.countAttempts(step.orderStepId()) + 1;
        Instant now = Instant.now();
        audit.appendAttempt(new IntegrationAttempt(null, step.orderStepId(), attemptNo, now, now,
                attemptOutcome(result.outcome()), result.errorCode(), order.correlationId()));
    }

    static IntegrationAttempt.Outcome attemptOutcome(SoapCallResult.Outcome outcome) {
        return switch (outcome) {
            case SUCCESS -> IntegrationAttempt.Outcome.SUCCEEDED;
            case BUSINESS_ERROR -> IntegrationAttempt.Outcome.BUSINESS_ERROR;
            case SOAP_FAULT -> IntegrationAttempt.Outcome.SOAP_FAULT;
            case CONNECT_TIMEOUT -> IntegrationAttempt.Outcome.CONNECT_TIMEOUT;
            case READ_TIMEOUT -> IntegrationAttempt.Outcome.READ_TIMEOUT;
            case HTTP_ERROR -> IntegrationAttempt.Outcome.HTTP_ERROR;
            case MALFORMED_RESPONSE -> IntegrationAttempt.Outcome.MALFORMED_RESPONSE;
            case UNEXPECTED_STRUCTURE -> IntegrationAttempt.Outcome.UNEXPECTED_STRUCTURE;
            case CONTRACT_NOT_VERIFIED -> IntegrationAttempt.Outcome.CONTRACT_NOT_VERIFIED;
            case PERMANENT_CONFIGURATION -> IntegrationAttempt.Outcome.PERMANENT_CONFIGURATION;
            case TRANSPORT_ERROR -> IntegrationAttempt.Outcome.TRANSPORT_ERROR;
        };
    }

    private static long elapsed(long startedNanos) {
        return (System.nanoTime() - startedNanos) / 1_000_000;
    }
}
