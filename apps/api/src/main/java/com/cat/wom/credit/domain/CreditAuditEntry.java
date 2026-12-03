package com.cat.wom.credit.domain;

import java.util.List;
import java.util.Map;

public record CreditAuditEntry(
        Long auditId,
        String entityType,
        long entityId,
        AuditAction action,
        String actorId,
        String actorName,
        Map<String, Object> beforeValues,
        Map<String, Object> afterValues,
        String correlationId,
        java.time.LocalDateTime createdAt
) {
    public static final String ENTITY_TYPE = "CREDIT_RECORD";
}
