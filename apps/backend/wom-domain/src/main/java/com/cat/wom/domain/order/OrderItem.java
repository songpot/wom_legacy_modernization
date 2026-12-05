package com.cat.wom.domain.order;

import java.util.List;

/**
 * One requested operation inside an order.
 *
 * <p>{@code legacyItemId} is the legacy {@code OrderItemId}. The reviewed
 * documents do not define it consistently (CLR-13), so it is optional and never
 * derived from a name at runtime.
 */
public record OrderItem(
        Long orderItemId,
        Long orderId,
        String itemType,
        Long legacyItemId,
        int sequence,
        ItemStatus status,
        String externalReference,
        List<OrderStep> steps) {

    public OrderItem {
        if (itemType == null || itemType.isBlank()) {
            throw new IllegalArgumentException("itemType is required");
        }
        if (sequence < 1) {
            throw new IllegalArgumentException("sequence must be >= 1");
        }
        if (status == null) {
            throw new IllegalArgumentException("status is required");
        }
        steps = steps == null ? List.of() : List.copyOf(steps);
    }

    public static OrderItem pending(int sequence, String itemType, Long legacyItemId) {
        return new OrderItem(null, null, itemType, legacyItemId, sequence, ItemStatus.PENDING, null, List.of());
    }

    public OrderItem withSteps(List<OrderStep> nextSteps) {
        return new OrderItem(orderItemId, orderId, itemType, legacyItemId, sequence, status, externalReference,
                nextSteps);
    }
}
