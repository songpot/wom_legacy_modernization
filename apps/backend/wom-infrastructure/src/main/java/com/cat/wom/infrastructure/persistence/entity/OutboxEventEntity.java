package com.cat.wom.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(schema = "integration", name = "outbox_events")
public class OutboxEventEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "event_id")
    private Long eventId;

    @Column(name = "aggregate_type")
    private String aggregateType;

    @Column(name = "aggregate_id")
    private Long aggregateId;

    @Column(name = "event_type")
    private String eventType;

    @Column(name = "payload")
    private String payload;

    private String status;

    private int attempts;

    @Column(name = "occurred_at")
    private Instant occurredAt;

    @Column(name = "next_attempt_at")
    private Instant nextAttemptAt;

    @Column(name = "published_at")
    private Instant publishedAt;

    @Column(name = "last_error_code")
    private String lastErrorCode;

    protected OutboxEventEntity() {
    }

    public static OutboxEventEntity pending(String aggregateType, long aggregateId, String eventType,
                                            String payload, Instant now) {
        OutboxEventEntity entity = new OutboxEventEntity();
        entity.aggregateType = aggregateType;
        entity.aggregateId = aggregateId;
        entity.eventType = eventType;
        entity.payload = payload;
        entity.status = "PENDING";
        entity.attempts = 0;
        entity.occurredAt = now;
        entity.nextAttemptAt = now;
        return entity;
    }

    public void markInProgress() {
        this.status = "IN_PROGRESS";
    }

    public void markPublished(Instant now) {
        this.status = "PUBLISHED";
        this.publishedAt = now;
        this.lastErrorCode = null;
    }

    public void markFailed(String errorCode, Instant nextAttemptAt, int maxAttempts) {
        this.attempts += 1;
        this.lastErrorCode = errorCode;
        this.nextAttemptAt = nextAttemptAt;
        this.status = this.attempts >= maxAttempts ? "FAILED" : "PENDING";
    }

    public Long getEventId() {
        return eventId;
    }

    public String getAggregateType() {
        return aggregateType;
    }

    public Long getAggregateId() {
        return aggregateId;
    }

    public String getEventType() {
        return eventType;
    }

    public String getPayload() {
        return payload;
    }

    public String getStatus() {
        return status;
    }

    public int getAttempts() {
        return attempts;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }

    public Instant getNextAttemptAt() {
        return nextAttemptAt;
    }

    public Instant getPublishedAt() {
        return publishedAt;
    }

    public String getLastErrorCode() {
        return lastErrorCode;
    }
}
