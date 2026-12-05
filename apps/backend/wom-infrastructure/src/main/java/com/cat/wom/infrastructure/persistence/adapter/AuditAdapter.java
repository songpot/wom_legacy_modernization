package com.cat.wom.infrastructure.persistence.adapter;

import com.cat.wom.application.port.AuditRepository;
import com.cat.wom.domain.audit.AuditAction;
import com.cat.wom.domain.audit.AuditEntry;
import com.cat.wom.domain.audit.AuditOutcome;
import com.cat.wom.infrastructure.persistence.entity.AuditEntryEntity;
import com.cat.wom.infrastructure.persistence.repo.AuditEntryJpaRepository;
import org.springframework.stereotype.Component;

@Component
public class AuditAdapter implements AuditRepository {

    private final AuditEntryJpaRepository repository;

    public AuditAdapter(AuditEntryJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public AuditEntry append(AuditEntry entry) {
        AuditEntryEntity saved = repository.save(AuditEntryEntity.of(
                entry.occurredAt(),
                entry.actorSubject(),
                entry.actorLogin(),
                entry.action().name(),
                entry.module(),
                entry.resourceType(),
                entry.resourceId(),
                entry.outcome().name(),
                entry.correlationId(),
                entry.beforeValue(),
                entry.afterValue()));
        return new AuditEntry(saved.getAuditId(), saved.getOccurredAt(), saved.getActorSubject(),
                saved.getActorLogin(), AuditAction.valueOf(saved.getAction()), saved.getModule(),
                saved.getResourceType(), saved.getResourceId(), AuditOutcome.valueOf(saved.getOutcome()),
                saved.getCorrelationId(), saved.getBeforeValue(), saved.getAfterValue());
    }
}
