package com.cat.wom.infrastructure.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

@Entity
@Table(schema = "audit", name = "audit_entry")
public class AuditEntryEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "audit_id")
    private Long auditId;

    @Column(name = "occurred_at")
    private Instant occurredAt;

    @Column(name = "actor_subject")
    private String actorSubject;

    @Column(name = "actor_login")
    private String actorLogin;

    private String action;
    private String module;

    @Column(name = "resource_type")
    private String resourceType;

    @Column(name = "resource_id")
    private String resourceId;

    private String outcome;

    @Column(name = "correlation_id")
    private String correlationId;

    @Column(name = "before_value")
    private String beforeValue;

    @Column(name = "after_value")
    private String afterValue;

    protected AuditEntryEntity() {
    }

    public static AuditEntryEntity of(Instant occurredAt, String actorSubject, String actorLogin, String action,
                                      String module, String resourceType, String resourceId, String outcome,
                                      String correlationId, String beforeValue, String afterValue) {
        AuditEntryEntity entity = new AuditEntryEntity();
        entity.occurredAt = occurredAt;
        entity.actorSubject = actorSubject;
        entity.actorLogin = actorLogin;
        entity.action = action;
        entity.module = module;
        entity.resourceType = resourceType;
        entity.resourceId = resourceId;
        entity.outcome = outcome;
        entity.correlationId = correlationId;
        entity.beforeValue = beforeValue;
        entity.afterValue = afterValue;
        return entity;
    }

    public Long getAuditId() {
        return auditId;
    }

    public Instant getOccurredAt() {
        return occurredAt;
    }

    public String getActorSubject() {
        return actorSubject;
    }

    public String getActorLogin() {
        return actorLogin;
    }

    public String getAction() {
        return action;
    }

    public String getModule() {
        return module;
    }

    public String getResourceType() {
        return resourceType;
    }

    public String getResourceId() {
        return resourceId;
    }

    public String getOutcome() {
        return outcome;
    }

    public String getCorrelationId() {
        return correlationId;
    }

    public String getBeforeValue() {
        return beforeValue;
    }

    public String getAfterValue() {
        return afterValue;
    }
}
