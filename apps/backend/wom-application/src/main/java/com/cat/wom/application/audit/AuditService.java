package com.cat.wom.application.audit;

import com.cat.wom.application.port.ActorProvider;
import com.cat.wom.application.port.AuditRepository;
import com.cat.wom.domain.audit.AuditAction;
import com.cat.wom.domain.audit.AuditEntry;
import com.cat.wom.domain.audit.AuditOutcome;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.UUID;

/**
 * Writes the audit trail in the same transaction as the change it records, so a
 * rolled-back change never leaves an audit row claiming success.
 */
@Service
public class AuditService {

    private final AuditRepository repository;
    private final ActorProvider actors;

    public AuditService(AuditRepository repository, ActorProvider actors) {
        this.repository = repository;
        this.actors = actors;
    }

    @Transactional
    public AuditEntry record(AuditAction action, String module, String resourceType, Object resourceId,
                             AuditOutcome outcome, String before, String after) {
        ActorProvider.Actor actor = actors.currentActor();
        AuditEntry entry = new AuditEntry(
                null,
                Instant.now(),
                actor == null ? null : actor.subject(),
                actor == null ? null : actor.login(),
                action,
                module,
                resourceType,
                resourceId == null ? null : String.valueOf(resourceId),
                outcome,
                currentCorrelationId(),
                before,
                after);
        return repository.append(entry);
    }

    /** Correlation id comes from the servlet filter (MDC); a random one keeps values non-null. */
    private String currentCorrelationId() {
        String fromMdc = org.slf4j.MDC.get("correlationId");
        return fromMdc == null ? UUID.randomUUID().toString() : fromMdc;
    }
}
