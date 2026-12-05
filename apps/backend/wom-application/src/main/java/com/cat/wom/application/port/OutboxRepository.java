package com.cat.wom.application.port;

import com.cat.wom.domain.order.OutboxEvent;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Transactional outbox port.
 *
 * <p>{@link #append} must run in the caller's transaction so the business change
 * and the work intent commit together. Claiming and acknowledging are separate
 * transactions owned by the dispatcher.
 *
 * <p>Delivery is at-least-once: a crash between the remote call and the ack makes
 * the event due again after its lease expires. Exactly-once delivery to an
 * external SOAP system cannot be guaranteed by a local database transaction.
 */
public interface OutboxRepository {

    void append(OutboxEvent event);

    /**
     * Claims up to {@code limit} due events for one worker, incrementing their
     * attempt count and setting a lease until {@code now + lease}. Two workers
     * never receive the same row: the claim is one statement with
     * {@code FOR UPDATE SKIP LOCKED}.
     */
    List<OutboxEvent> claimDue(String workerId, int limit, Instant now, Duration lease, int maxAttempts);

    /**
     * Acknowledges a successful delivery. Returns {@code false} when the claim is
     * no longer owned by {@code claimToken} (stale worker).
     */
    boolean markPublished(long eventId, String claimToken, Instant now, String outcome);

    /** Reschedules a retryable event. Returns {@code false} for a stale claim. */
    boolean markRetry(long eventId, String claimToken, String errorCode, String outcome,
                      Instant nextAttemptAt, Instant now);

    /**
     * Moves an event to a terminal state. {@code manualReview=true} uses REVIEW;
     * otherwise FAILED (business rejection). Returns {@code false} for a stale claim.
     */
    boolean markTerminal(long eventId, String claimToken, String errorCode, String outcome,
                         boolean manualReview, Instant now);

    /** Returns expired IN_PROGRESS rows to PENDING; safe to run in every worker. */
    int recoverExpiredClaims(Instant now);

    /** Moves PENDING events that exhausted their attempts to REVIEW. */
    int moveExhaustedToReview(int maxAttempts, Instant now);

    long countByStatus(OutboxEvent.Status status);

    long countExpiredLeases(Instant now);

    Map<String, Long> countByStatus();

    List<OutboxEvent> recent(int limit);
}
