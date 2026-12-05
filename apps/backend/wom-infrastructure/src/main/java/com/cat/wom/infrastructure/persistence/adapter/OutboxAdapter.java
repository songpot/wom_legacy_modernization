package com.cat.wom.infrastructure.persistence.adapter;

import com.cat.wom.application.port.OutboxRepository;
import com.cat.wom.domain.order.OutboxEvent;
import com.cat.wom.infrastructure.persistence.entity.OutboxEventEntity;
import com.cat.wom.infrastructure.persistence.repo.OutboxEventJpaRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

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
    public List<OutboxEvent> claimDue(String workerId, int limit, Instant now, Duration lease, int maxAttempts) {
        if (limit < 1) {
            throw new IllegalArgumentException("limit must be >= 1");
        }
        if (maxAttempts < 1) {
            throw new IllegalArgumentException("maxAttempts must be >= 1");
        }
        List<OutboxEventEntity> due = repository.lockDue(now, limit, maxAttempts);
        due.forEach(entity -> entity.claim(workerId, UUID.randomUUID().toString(), now, now.plus(lease)));
        repository.flush();
        return due.stream().map(OutboxAdapter::toDomain).toList();
    }

    @Override
    @Transactional
    public boolean markPublished(long eventId, String claimToken, Instant now, String outcome) {
        return owned(eventId, claimToken, now).map(entity -> {
            entity.markPublished(now, outcome);
            return true;
        }).orElse(false);
    }

    @Override
    @Transactional
    public boolean markRetry(long eventId, String claimToken, String errorCode, String outcome,
                             Instant nextAttemptAt, Instant now) {
        return owned(eventId, claimToken, now).map(entity -> {
            entity.markRetry(errorCode, outcome, nextAttemptAt);
            return true;
        }).orElse(false);
    }

    @Override
    @Transactional
    public boolean markTerminal(long eventId, String claimToken, String errorCode, String outcome,
                                boolean manualReview, Instant now) {
        return owned(eventId, claimToken, now).map(entity -> {
            entity.markTerminal(manualReview ? "REVIEW" : "FAILED", errorCode, outcome);
            return true;
        }).orElse(false);
    }

    @Override
    @Transactional
    public int recoverExpiredClaims(Instant now) {
        return repository.recoverExpired(now);
    }

    @Override
    @Transactional
    public int moveExhaustedToReview(int maxAttempts, Instant now) {
        return repository.moveExhaustedToReview(maxAttempts);
    }

    @Override
    public long countByStatus(OutboxEvent.Status status) {
        return repository.countByStatus(status.name());
    }

    @Override
    public long countExpiredLeases(Instant now) {
        return repository.countExpiredLeases(now);
    }

    @Override
    public Map<String, Long> countByStatus() {
        Map<String, Long> result = new LinkedHashMap<>();
        repository.countGroupedByStatus()
                .forEach(row -> result.put((String) row[0], ((Number) row[1]).longValue()));
        return result;
    }

    @Override
    public List<OutboxEvent> recent(int limit) {
        if (limit < 1) {
            throw new IllegalArgumentException("limit must be >= 1");
        }
        return repository.findTop50ByOrderByEventIdDesc().stream()
                .limit(limit)
                .map(OutboxAdapter::toDomain)
                .toList();
    }

    /**
     * Acks are fenced: only the worker holding the current claim token may update
     * the row, so an expired worker cannot overwrite a newer claim.
     */
    private java.util.Optional<OutboxEventEntity> owned(long eventId, String claimToken, Instant now) {
        if (claimToken == null || claimToken.isBlank()) {
            return java.util.Optional.empty();
        }
        return repository.findOwnedForUpdate(eventId, claimToken, now);
    }

    private static OutboxEvent toDomain(OutboxEventEntity entity) {
        return new OutboxEvent(entity.getEventId(), entity.getAggregateType(), entity.getAggregateId(),
                entity.getEventType(), entity.getPayload(), OutboxEvent.Status.valueOf(entity.getStatus()),
                entity.getAttempts(), entity.getOccurredAt(), entity.getNextAttemptAt(),
                entity.getPublishedAt(), entity.getLastErrorCode(), entity.getClaimToken(),
                entity.getWorkerId(), entity.getLeaseUntil(), entity.getLastOutcome());
    }
}
