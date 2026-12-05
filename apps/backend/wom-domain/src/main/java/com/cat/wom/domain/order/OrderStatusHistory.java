package com.cat.wom.domain.order;

import java.time.Instant;

/**
 * Append-only audit row for an order status change. No update or delete exists:
 * the history is the evidence of how an order reached its state.
 */
public record OrderStatusHistory(
        Long historyId,
        long orderId,
        OrderStatus fromStatus,
        OrderStatus toStatus,
        TransitionTrigger trigger,
        String reasonCode,
        String actor,
        String correlationId,
        Instant occurredAt) {

    public OrderStatusHistory {
        if (fromStatus == null || toStatus == null || trigger == null) {
            throw new IllegalArgumentException("fromStatus, toStatus and trigger are required");
        }
        if (occurredAt == null) {
            throw new IllegalArgumentException("occurredAt is required");
        }
        if (reasonCode != null && reasonCode.length() > 60) {
            throw new IllegalArgumentException("reasonCode is too long");
        }
    }
}
