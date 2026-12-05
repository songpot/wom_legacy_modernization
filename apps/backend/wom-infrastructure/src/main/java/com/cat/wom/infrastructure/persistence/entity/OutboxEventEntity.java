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

    @Column(name = "claimed_at")
    private Instant claimedAt;

    @Column(name = "lease_until")
    private Instant leaseUntil;

    @Column(name = "worker_id")
    private String workerId;

    @Column(name = "claim_token")
    private String claimToken;

    @Column(name = "last_outcome")
    private String lastOutcome;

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

    public void claim(String workerId, String claimToken, Instant now, Instant leaseUntil) {
        this.status = "IN_PROGRESS";
        this.workerId = workerId;
        this.claimToken = claimToken;
        this.claimedAt = now;
        this.leaseUntil = leaseUntil;
        this.attempts += 1;
    }

    public void markPublished(Instant now, String outcome) {
        this.status = "PUBLISHED";
        this.publishedAt = now;
        this.lastOutcome = outcome;
        this.lastErrorCode = null;
        this.leaseUntil = null;
        this.workerId = null;
        this.claimToken = null;
    }

    public void markRetry(String errorCode, String outcome, Instant nextAttemptAt) {
        this.status = "PENDING";
        this.lastErrorCode = errorCode;
        this.lastOutcome = outcome;
        this.nextAttemptAt = nextAttemptAt;
        this.leaseUntil = null;
        this.workerId = null;
        this.claimToken = null;
    }

    public void markTerminal(String status, String errorCode, String outcome) {
        this.status = status;
        this.lastErrorCode = errorCode;
        this.lastOutcome = outcome;
        this.leaseUntil = null;
        this.workerId = null;
        this.claimToken = null;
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

    public Instant getClaimedAt() {
        return claimedAt;
    }

    public Instant getLeaseUntil() {
        return leaseUntil;
    }

    public String getWorkerId() {
        return workerId;
    }

    public String getClaimToken() {
        return claimToken;
    }

    public String getLastOutcome() {
        return lastOutcome;
    }
}
