package com.cat.wom.credit.infrastructure;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "credit_audit")
public class CreditAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long auditId;

    @Column(name = "entity_type", nullable = false, length = 50)
    private String entityType;

    @Column(name = "entity_id", nullable = false)
    private long entityId;

    @Column(name = "action", nullable = false, length = 20)
    private String action;

    @Column(name = "actor_id", nullable = false, length = 50)
    private String actorId;

    @Column(name = "actor_name", nullable = false, length = 100)
    private String actorName;

    @Column(name = "before_values")
    private String beforeValues;

    @Column(name = "after_values")
    private String afterValues;

    @Column(name = "correlation_id", length = 64)
    private String correlationId;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    protected CreditAuditEntity() {
    }

    public CreditAuditEntity(String entityType, long entityId, String action, String actorId, String actorName,
            String beforeValues, String afterValues, String correlationId, LocalDateTime createdAt) {
        this.entityType = entityType;
        this.entityId = entityId;
        this.action = action;
        this.actorId = actorId;
        this.actorName = actorName;
        this.beforeValues = beforeValues;
        this.afterValues = afterValues;
        this.correlationId = correlationId;
        this.createdAt = createdAt;
    }

    public Long getAuditId() {
        return auditId;
    }

    public String getEntityType() {
        return entityType;
    }

    public long getEntityId() {
        return entityId;
    }

    public String getAction() {
        return action;
    }

    public String getActorId() {
        return actorId;
    }

    public String getActorName() {
        return actorName;
    }

    public String getBeforeValues() {
        return beforeValues;
    }

    public String getAfterValues() {
        return afterValues;
    }

    public String getCorrelationId() {
        return correlationId;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
