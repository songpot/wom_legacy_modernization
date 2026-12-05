package com.cat.wom.application.order;

import com.cat.wom.application.exception.NotFoundException;
import com.cat.wom.application.port.OrderRepository;
import com.cat.wom.application.port.OutboxRepository;
import com.cat.wom.domain.order.IntegrationAttempt;
import com.cat.wom.domain.order.Order;
import com.cat.wom.domain.order.OrderItem;
import com.cat.wom.domain.order.OrderStep;
import com.cat.wom.domain.shared.PageRequest;
import com.cat.wom.domain.shared.PageResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Read model for the POC order visibility API. It exposes only technical state:
 * no SOAP payloads, no subscriber data, no credentials.
 */
@Service
public class OrderQueryService {

    private final OrderRepository orders;
    private final OutboxRepository outbox;

    public OrderQueryService(OrderRepository orders, OutboxRepository outbox) {
        this.orders = orders;
        this.outbox = outbox;
    }

    @Transactional(readOnly = true)
    public PageResult<Order> search(OrderRepository.OrderSearchCriteria criteria, PageRequest pageRequest) {
        return orders.search(criteria, pageRequest);
    }

    @Transactional(readOnly = true)
    public Order detail(long orderId) {
        return orders.findById(orderId).orElseThrow(() -> new NotFoundException("Order", orderId));
    }

    @Transactional(readOnly = true)
    public List<OrderItem> items(long orderId) {
        return detail(orderId).items();
    }

    @Transactional(readOnly = true)
    public List<OrderStep> steps(long orderId) {
        detail(orderId);
        return orders.findSteps(orderId);
    }

    @Transactional(readOnly = true)
    public List<IntegrationAttempt> attempts(long orderId) {
        detail(orderId);
        return orders.findAttempts(orderId);
    }

    @Transactional(readOnly = true)
    public OutboxSummary outboxSummary() {
        Map<String, Long> counts = outbox.countByStatus();
        return new OutboxSummary(counts.getOrDefault("PENDING", 0L), counts.getOrDefault("IN_PROGRESS", 0L),
                counts.getOrDefault("PUBLISHED", 0L), counts.getOrDefault("FAILED", 0L),
                counts.getOrDefault("REVIEW", 0L), outbox.countExpiredLeases(Instant.now()));
    }

    public record OutboxSummary(long pending, long inProgress, long published, long failed, long review,
                                long expiredLeases) {
    }
}
