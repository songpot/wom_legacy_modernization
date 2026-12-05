package com.cat.wom.application.port;

import com.cat.wom.domain.audit.AuditEntry;

public interface AuditRepository {

    AuditEntry append(AuditEntry entry);
}
