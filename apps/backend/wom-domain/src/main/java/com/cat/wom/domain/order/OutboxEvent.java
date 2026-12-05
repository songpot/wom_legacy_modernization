package com.cat.wom.domain.order;

import java.time.Instant;

/**
 * Work intent stored in the same transaction as the business change.
 *
 * <p>The payload is a small JSON string owned by the application layer. Nothing
 * is published before the transaction commits; delivery is at-least-once and the
 * consumer must tolerate a duplicate.
 */
public record OutboxEvent(
        Long eventId,
        String aggregateType,
        long aggregateId,
        String eventType,
        String payload,
        Status status,
        int attempts,
        Instant occurredAt,
        Instant nextAttemptAt,
        Instant publishedAt,
        String lastErrorCode) {

    public enum Status {
        PENDING,
        IN_PROGRESS,
        PUBLISHED,
        FAILED
    }

    public OutboxEvent {
        if (aggregateType == null || aggregateType.isBlank()) {
            throw new IllegalArgumentException("aggregateType is required");
        }
        if (eventType == null || eventType.isBlank()) {
            throw new IllegalArgumentException("eventType is required");
        }
        if (occurredAt == null || status == null) {
            throw new IllegalArgumentException("occurredAt and status are required");
        }
        if (attempts < 0) {
            throw new IllegalArgumentException("attempts must be >= 0");
        }
    }

    public static OutboxEvent pending(String aggregateType, long aggregateId, String eventType, String payload,
                                      Instant now) {
        return new OutboxEvent(null, aggregateType, aggregateId, eventType, payload, Status.PENDING, 0,
                now, now, null, null);
    }
}
