package com.cat.wom.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

import java.time.Instant;

/** Persistence mapping of one order. All timestamps are stored as UTC instants. */
@Entity
@Table(schema = "integration", name = "orders")
public class OrderEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "order_id")
    private Long orderId;

    @Column(name = "correlation_id")
    private String correlationId;

    @Column(name = "idempotency_key")
    private String idempotencyKey;

    @Column(name = "source_system")
    private String sourceSystem;

    @Column(name = "business_code")
    private String businessCode;

    @Column(name = "call_type")
    private String callType;

    private String status;

    @Version
    private long version;

    @Column(name = "submitted_at")
    private Instant submittedAt;

    @Column(name = "updated_at")
    private Instant updatedAt;

    protected OrderEntity() {
    }

    private OrderEntity(String correlationId, String idempotencyKey, String sourceSystem, String businessCode,
                        String callType, String status, Instant submittedAt, Instant updatedAt) {
        this.correlationId = correlationId;
        this.idempotencyKey = idempotencyKey;
        this.sourceSystem = sourceSystem;
        this.businessCode = businessCode;
        this.callType = callType;
        this.status = status;
        this.submittedAt = submittedAt;
        this.updatedAt = updatedAt;
    }

    public static OrderEntity received(String correlationId, String idempotencyKey, String sourceSystem,
                                       String businessCode, String callType, String status, Instant now) {
        return new OrderEntity(correlationId, idempotencyKey, sourceSystem, businessCode, callType, status, now, now);
    }

    public void applyStatus(String next, Instant now) {
        this.status = next;
        this.updatedAt = now;
    }

    public Long getOrderId() {
        return orderId;
    }

    public String getCorrelationId() {
        return correlationId;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public String getSourceSystem() {
        return sourceSystem;
    }

    public String getBusinessCode() {
        return businessCode;
    }

    public String getCallType() {
        return callType;
    }

    public String getStatus() {
        return status;
    }

    public long getVersion() {
        return version;
    }

    public Instant getSubmittedAt() {
        return submittedAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
