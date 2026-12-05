package com.cat.wom.domain.order;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Order aggregate root of the integration foundation.
 *
 * <p>The legacy order schema is not verified, so this record only carries fields
 * that the new design needs (DOCUMENTED / DERIVED_FROM_DOCUMENT /
 * TECHNICAL_DESIGN classification is in the design document). It is deliberately
 * free of SOAP and persistence types.
 */
public record Order(
        Long orderId,
        String correlationId,
        String idempotencyKey,
        String sourceSystem,
        String businessCode,
        String callType,
        OrderStatus status,
        long version,
        Instant submittedAt,
        Instant updatedAt,
        List<OrderItem> items) {

    public static final String CALL_TYPE_SYNCHRONOUS = "S";
    public static final String CALL_TYPE_ASYNCHRONOUS = "A";

    public Order {
        correlationId = requireText(correlationId, "correlationId", 64);
        idempotencyKey = requireText(idempotencyKey, "idempotencyKey", 120);
        sourceSystem = requireText(sourceSystem, "sourceSystem", 40);
        Objects.requireNonNull(status, "status");
        Objects.requireNonNull(submittedAt, "submittedAt");
        Objects.requireNonNull(updatedAt, "updatedAt");
        if (callType == null || !List.of(CALL_TYPE_SYNCHRONOUS, CALL_TYPE_ASYNCHRONOUS).contains(callType)) {
            throw new IllegalArgumentException("callType must be S or A");
        }
        if (businessCode != null && businessCode.length() > 20) {
            throw new IllegalArgumentException("businessCode is too long");
        }
        items = items == null ? List.of() : List.copyOf(items);
    }

    /** A freshly received order: no external effect has happened yet. */
    public static Order received(String correlationId, String idempotencyKey, String sourceSystem,
                                 String businessCode, String callType, Instant now) {
        return new Order(null, correlationId, idempotencyKey, sourceSystem, businessCode, callType,
                OrderStatus.RECEIVED, 0L, now, now, List.of());
    }

    public Order withStatus(OrderStatus next, TransitionTrigger trigger, Instant now) {
        OrderStateMachine.requireTransition(status, next, trigger);
        return new Order(orderId, correlationId, idempotencyKey, sourceSystem, businessCode, callType,
                next, version, submittedAt, now, items);
    }

    public Order withItems(List<OrderItem> nextItems) {
        return new Order(orderId, correlationId, idempotencyKey, sourceSystem, businessCode, callType,
                status, version, submittedAt, updatedAt, nextItems);
    }

    public static String newCorrelationId() {
        return UUID.randomUUID().toString();
    }

    private static String requireText(String value, String field, int maxLength) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " is required");
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLength) {
            throw new IllegalArgumentException(field + " must be at most " + maxLength + " characters");
        }
        return trimmed;
    }
}
