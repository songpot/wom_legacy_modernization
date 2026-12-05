package com.cat.wom.domain.order;

import java.time.Instant;

/**
 * Work intent stored in the same transaction as the business change.
 *
 * <p>The payload is a small JSON string owned by the application layer. Nothing
 * is published before the transaction commits; delivery is at-least-once and the
 * consumer must tolerate a duplicate.
 *
 * <p>A claimed event carries the lease that proves ownership: {@code claimToken}
 * is the fencing token, {@code workerId} the claimant and {@code leaseUntil} the
 * moment after which another worker may reclaim the row. Acknowledgement is only
 * accepted from the worker that still owns the current token.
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
        String lastErrorCode,
        String claimToken,
        String workerId,
        Instant leaseUntil,
        String lastOutcome) {

    public enum Status {
        PENDING,
        IN_PROGRESS,
        PUBLISHED,
        /** Terminal business outcome: the external system rejected the request. */
        FAILED,
        /** Terminal technical outcome: a human must inspect the event. */
        REVIEW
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
                now, now, null, null, null, null, null, null);
    }

    public static OutboxEvent pending(String aggregateType, long aggregateId, String eventType, String payload,
                                      Status status, int attempts, Instant occurredAt, Instant nextAttemptAt,
                                      Instant publishedAt, String lastErrorCode) {
        return new OutboxEvent(null, aggregateType, aggregateId, eventType, payload, status, attempts, occurredAt,
                nextAttemptAt, publishedAt, lastErrorCode, null, null, null, null);
    }

    /** True when the lease is still valid at {@code now}. */
    public boolean leaseValidAt(Instant now) {
        return status == Status.IN_PROGRESS && leaseUntil != null && leaseUntil.isAfter(now);
    }
}
