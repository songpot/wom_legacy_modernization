package com.cat.wom.application.port;

import com.cat.wom.domain.order.OutboxEvent;

import java.time.Instant;
import java.util.List;

/**
 * Transactional outbox port.
 *
 * <p>{@link #append} must run in the caller's transaction so the business change
 * and the work intent commit together. Claiming and acknowledging are separate
 * transactions owned by the dispatcher.
 */
public interface OutboxRepository {

    void append(OutboxEvent event);

    /**
     * Claims up to {@code limit} due events for one worker. Claiming is a single
     * SQL statement, so two workers never receive the same row.
     */
    List<OutboxEvent> claimDue(int limit, Instant now);

    void markPublished(long eventId, Instant now);

    /**
     * Records a failed delivery. The row is never deleted: after
     * {@code maxAttempts} it is marked FAILED so the failure stays visible.
     */
    void markFailed(long eventId, String errorCode, Instant nextAttemptAt, int maxAttempts);

    long countByStatus(OutboxEvent.Status status);
}
