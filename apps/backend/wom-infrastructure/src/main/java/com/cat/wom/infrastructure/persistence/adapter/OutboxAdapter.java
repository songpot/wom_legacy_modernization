package com.cat.wom.infrastructure.persistence.adapter;

import com.cat.wom.application.port.OutboxRepository;
import com.cat.wom.domain.order.OutboxEvent;
import com.cat.wom.infrastructure.persistence.entity.OutboxEventEntity;
import com.cat.wom.infrastructure.persistence.repo.OutboxEventJpaRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Component
public class OutboxAdapter implements OutboxRepository {

    private final OutboxEventJpaRepository repository;

    public OutboxAdapter(OutboxEventJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public void append(OutboxEvent event) {
        repository.save(OutboxEventEntity.pending(event.aggregateType(), event.aggregateId(), event.eventType(),
                event.payload(), event.occurredAt()));
    }

    @Override
    @Transactional
    public List<OutboxEvent> claimDue(int limit, Instant now) {
        if (limit < 1) {
            throw new IllegalArgumentException("limit must be >= 1");
        }
        List<OutboxEventEntity> due = repository.lockDue(now, limit);
        due.forEach(OutboxEventEntity::markInProgress);
        repository.flush();
        return due.stream().map(OutboxAdapter::toDomain).toList();
    }

    @Override
    @Transactional
    public void markPublished(long eventId, Instant now) {
        repository.findById(eventId).ifPresent(entity -> entity.markPublished(now));
    }

    @Override
    @Transactional
    public void markFailed(long eventId, String errorCode, Instant nextAttemptAt, int maxAttempts) {
        repository.findById(eventId)
                .ifPresent(entity -> entity.markFailed(errorCode, nextAttemptAt, maxAttempts));
    }

    @Override
    public long countByStatus(OutboxEvent.Status status) {
        return repository.countByStatus(status.name());
    }

    private static OutboxEvent toDomain(OutboxEventEntity entity) {
        return new OutboxEvent(entity.getEventId(), entity.getAggregateType(), entity.getAggregateId(),
                entity.getEventType(), entity.getPayload(), OutboxEvent.Status.valueOf(entity.getStatus()),
                entity.getAttempts(), entity.getOccurredAt(), entity.getNextAttemptAt(),
                entity.getPublishedAt(), entity.getLastErrorCode());
    }
}
