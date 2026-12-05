package com.cat.wom.application.port;

import com.cat.wom.domain.order.IntegrationAttempt;
import com.cat.wom.domain.order.OrderStatusHistory;

/** Append-only records around an order: status history and transport attempts. */
public interface OrderAuditRepository {

    void appendHistory(OrderStatusHistory history);

    IntegrationAttempt appendAttempt(IntegrationAttempt attempt);

    long countAttempts(long orderStepId);
}
