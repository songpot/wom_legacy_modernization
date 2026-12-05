package com.cat.wom.domain.audit;

import java.time.Instant;

/** One audit record. Passwords, tokens and secrets are never stored here. */
public record AuditEntry(
        Long auditId,
        Instant occurredAt,
        String actorSubject,
        String actorLogin,
        AuditAction action,
        String module,
        String resourceType,
        String resourceId,
        AuditOutcome outcome,
        String correlationId,
        String beforeValue,
        String afterValue) {

    public AuditEntry {
        if (action == null) {
            throw new IllegalArgumentException("action is required");
        }
        if (module == null || module.isBlank()) {
            throw new IllegalArgumentException("module is required");
        }
        if (resourceType == null || resourceType.isBlank()) {
            throw new IllegalArgumentException("resourceType is required");
        }
        if (outcome == null) {
            throw new IllegalArgumentException("outcome is required");
        }
        beforeValue = truncate(beforeValue);
        afterValue = truncate(afterValue);
    }

    private static String truncate(String value) {
        if (value == null) {
            return null;
        }
        return value.length() <= 4000 ? value : value.substring(0, 4000);
    }
}
