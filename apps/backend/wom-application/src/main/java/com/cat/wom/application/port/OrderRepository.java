package com.cat.wom.application.port;

import com.cat.wom.domain.order.Order;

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
}
