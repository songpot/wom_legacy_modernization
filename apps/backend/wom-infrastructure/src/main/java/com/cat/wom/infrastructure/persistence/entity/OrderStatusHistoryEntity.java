package com.cat.wom.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(schema = "integration", name = "order_status_history")
public class OrderStatusHistoryEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "history_id")
    private Long historyId;

    @Column(name = "order_id")
    private Long orderId;

    @Column(name = "from_status")
    private String fromStatus;

    @Column(name = "to_status")
    private String toStatus;

    @Column(name = "trigger_type")
    private String triggerType;

    @Column(name = "reason_code")
    private String reasonCode;

    private String actor;

    @Column(name = "correlation_id")
    private String correlationId;

    @Column(name = "occurred_at")
    private Instant occurredAt;

    protected OrderStatusHistoryEntity() {
    }

    public static OrderStatusHistoryEntity of(long orderId, String fromStatus, String toStatus, String triggerType,
                                              String reasonCode, String actor, String correlationId, Instant occurredAt) {
        OrderStatusHistoryEntity entity = new OrderStatusHistoryEntity();
        entity.orderId = orderId;
        entity.fromStatus = fromStatus;
        entity.toStatus = toStatus;
        entity.triggerType = triggerType;
        entity.reasonCode = reasonCode;
        entity.actor = actor;
        entity.correlationId = correlationId;
        entity.occurredAt = occurredAt;
        return entity;
    }

    public Long getHistoryId() {
        return historyId;
    }

    public Long getOrderId() {
        return orderId;
    }

    public String getFromStatus() {
        return fromStatus;
    }

    public String getToStatus() {
        return toStatus;
    }

    public String getTriggerType() {
        return triggerType;
    }

    public String getReasonCode() {
        return reasonCode;
    }

    public String getActor() {
        return actor;
    }

    public String getCorrelationId() {
        return correlationId;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }
}
