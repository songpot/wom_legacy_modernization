package com.cat.wom.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(schema = "integration", name = "order_steps")
public class OrderStepEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "order_step_id")
    private Long orderStepId;

    @Column(name = "order_item_id")
    private Long orderItemId;

    private int sequence;

    @Column(name = "target_system")
    private String targetSystem;

    private String operation;

    private String status;

    @Column(name = "attempt_count")
    private int attemptCount;

    @Column(name = "last_error_code")
    private String lastErrorCode;

    protected OrderStepEntity() {
    }

    public static OrderStepEntity of(long orderItemId, int sequence, String targetSystem, String operation,
                                     String status) {
        OrderStepEntity entity = new OrderStepEntity();
        entity.orderItemId = orderItemId;
        entity.sequence = sequence;
        entity.targetSystem = targetSystem;
        entity.operation = operation;
        entity.status = status;
        return entity;
    }

    public void apply(String status, String errorCode, int attemptCount) {
        this.status = status;
        this.lastErrorCode = errorCode;
        this.attemptCount = attemptCount;
    }

    public Long getOrderStepId() {
        return orderStepId;
    }

    public Long getOrderItemId() {
        return orderItemId;
    }

    public int getSequence() {
        return sequence;
    }

    public String getTargetSystem() {
        return targetSystem;
    }

    public String getOperation() {
        return operation;
    }

    public String getStatus() {
        return status;
    }

    public int getAttemptCount() {
        return attemptCount;
    }

    public String getLastErrorCode() {
        return lastErrorCode;
    }
}
