package com.cat.wom.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(schema = "integration", name = "integration_attempts")
public class IntegrationAttemptEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "attempt_id")
    private Long attemptId;

    @Column(name = "order_step_id")
    private Long orderStepId;

    @Column(name = "attempt_no")
    private int attemptNo;

    @Column(name = "started_at")
    private Instant startedAt;

    @Column(name = "finished_at")
    private Instant finishedAt;

    private String outcome;

    @Column(name = "error_code")
    private String errorCode;

    @Column(name = "correlation_id")
    private String correlationId;

    protected IntegrationAttemptEntity() {
    }

    public static IntegrationAttemptEntity of(long orderStepId, int attemptNo, Instant startedAt, Instant finishedAt,
                                              String outcome, String errorCode, String correlationId) {
        IntegrationAttemptEntity entity = new IntegrationAttemptEntity();
        entity.orderStepId = orderStepId;
        entity.attemptNo = attemptNo;
        entity.startedAt = startedAt;
        entity.finishedAt = finishedAt;
        entity.outcome = outcome;
        entity.errorCode = errorCode;
        entity.correlationId = correlationId;
        return entity;
    }

    public Long getAttemptId() {
        return attemptId;
    }

    public Long getOrderStepId() {
        return orderStepId;
    }

    public int getAttemptNo() {
        return attemptNo;
    }

    public Instant getStartedAt() {
        return startedAt;
    }

    public Instant getFinishedAt() {
        return finishedAt;
    }

    public String getOutcome() {
        return outcome;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public String getCorrelationId() {
        return correlationId;
    }
}
