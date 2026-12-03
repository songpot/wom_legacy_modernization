package com.cat.wom.credit.domain;

import java.util.List;

/** Audit writes join the business transaction; the adapter must not start a new one. */
public interface AuditTrail {

    void append(CreditAuditEntry entry);

    List<CreditAuditEntry> findByEntity(String entityType, long entityId);
}
