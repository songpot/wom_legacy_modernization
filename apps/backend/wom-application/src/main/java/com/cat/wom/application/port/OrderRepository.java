package com.cat.wom.application.port;

import com.cat.wom.domain.order.IntegrationAttempt;
import com.cat.wom.domain.order.Order;
import com.cat.wom.domain.order.OrderStep;
import com.cat.wom.domain.order.OrderStatus;
import com.cat.wom.domain.order.StepStatus;
import com.cat.wom.domain.shared.PageRequest;
import com.cat.wom.domain.shared.PageResult;

import java.util.List;
import java.util.Optional;

/** Persistence port for the order aggregate. */
public interface OrderRepository {

    /**
     * Inserts or updates the order with its items and steps.
     *
     * @throws com.cat.wom.application.exception.ConflictException when the
     *         optimistic-lock version changed concurrently
     */
    Order save(Order order);

    Optional<Order> findById(long orderId);

    Optional<Order> findByIdempotencyKey(String idempotencyKey);

    /** Updates one integration step after an attempt. */
    void updateStep(long orderStepId, StepStatus status, String errorCode, int attemptCount);

    /** All steps of the order, in item/step order. */
    List<OrderStep> findSteps(long orderId);

    /** Attempt history of the order, newest first. Never contains SOAP bodies. */
    List<IntegrationAttempt> findAttempts(long orderId);

    PageResult<Order> search(OrderSearchCriteria criteria, PageRequest pageRequest);

    long countByStatus(OrderStatus status);

    /** Read-only filter for the POC order visibility API. */
    record OrderSearchCriteria(String correlationId, String idempotencyKey, String status) {
    }
}
