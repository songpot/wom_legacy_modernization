package com.cat.wom.application.order;

import com.cat.wom.application.exception.NotFoundException;
import com.cat.wom.application.port.OrderAuditRepository;
import com.cat.wom.application.port.OrderRepository;
import com.cat.wom.domain.order.Order;
import com.cat.wom.domain.order.OrderStatus;
import com.cat.wom.domain.order.OrderStatusHistory;
import com.cat.wom.domain.order.TransitionTrigger;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * The only application entry point that changes an order status. It always
 * writes the append-only history row in the same transaction as the state
 * change, so the two can never disagree.
 */
@Service
public class OrderLifecycleService {

    private final OrderRepository orders;
    private final OrderAuditRepository audit;

    public OrderLifecycleService(OrderRepository orders, OrderAuditRepository audit) {
        this.orders = orders;
        this.audit = audit;
    }

    @Transactional
    public Order transition(long orderId, OrderStatus target, TransitionTrigger trigger, String reasonCode,
                            String actor) {
        Order current = orders.findById(orderId)
                .orElseThrow(() -> new NotFoundException("Order", orderId));
        Instant now = Instant.now();
        Order updated = current.withStatus(target, trigger, now);
        Order saved = orders.save(updated);
        audit.appendHistory(new OrderStatusHistory(null, orderId, current.status(), target, trigger, reasonCode,
                actor, current.correlationId(), now));
        return saved;
    }
}
