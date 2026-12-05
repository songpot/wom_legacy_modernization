package com.cat.wom.infrastructure.persistence.adapter;

import com.cat.wom.application.port.OrderAuditRepository;
import com.cat.wom.domain.order.IntegrationAttempt;
import com.cat.wom.domain.order.OrderStatusHistory;
import com.cat.wom.infrastructure.persistence.entity.IntegrationAttemptEntity;
import com.cat.wom.infrastructure.persistence.entity.OrderStatusHistoryEntity;
import com.cat.wom.infrastructure.persistence.repo.IntegrationAttemptJpaRepository;
import com.cat.wom.infrastructure.persistence.repo.OrderStatusHistoryJpaRepository;
import org.springframework.stereotype.Component;

@Component
public class OrderAuditAdapter implements OrderAuditRepository {

    private final OrderStatusHistoryJpaRepository history;
    private final IntegrationAttemptJpaRepository attempts;

    public OrderAuditAdapter(OrderStatusHistoryJpaRepository history,
                             IntegrationAttemptJpaRepository attempts) {
        this.history = history;
        this.attempts = attempts;
    }

    @Override
    public void appendHistory(OrderStatusHistory entry) {
        history.save(OrderStatusHistoryEntity.of(entry.orderId(), entry.fromStatus().name(),
                entry.toStatus().name(), entry.trigger().name(), entry.reasonCode(), entry.actor(),
                entry.correlationId(), entry.occurredAt()));
    }

    @Override
    public IntegrationAttempt appendAttempt(IntegrationAttempt attempt) {
        IntegrationAttemptEntity saved = attempts.save(IntegrationAttemptEntity.of(attempt.orderStepId(),
                attempt.attemptNo(), attempt.startedAt(), attempt.finishedAt(), attempt.outcome().name(),
                attempt.errorCode(), attempt.correlationId()));
        return new IntegrationAttempt(saved.getAttemptId(), saved.getOrderStepId(), saved.getAttemptNo(),
                saved.getStartedAt(), saved.getFinishedAt(),
                IntegrationAttempt.Outcome.valueOf(saved.getOutcome()), saved.getErrorCode(),
                saved.getCorrelationId());
    }

    @Override
    public long countAttempts(long orderStepId) {
        return attempts.countByOrderStepId(orderStepId);
    }
}
