package com.cat.wom.infrastructure.persistence.adapter;

import com.cat.wom.application.exception.ConflictException;
import com.cat.wom.application.exception.NotFoundException;
import com.cat.wom.application.port.OrderRepository;
import com.cat.wom.domain.order.ItemStatus;
import com.cat.wom.domain.order.Order;
import com.cat.wom.domain.order.OrderItem;
import com.cat.wom.domain.order.OrderStatus;
import com.cat.wom.domain.order.OrderStep;
import com.cat.wom.domain.order.StepStatus;
import com.cat.wom.infrastructure.persistence.entity.OrderEntity;
import com.cat.wom.infrastructure.persistence.entity.OrderItemEntity;
import com.cat.wom.infrastructure.persistence.entity.OrderStepEntity;
import com.cat.wom.infrastructure.persistence.repo.OrderItemJpaRepository;
import com.cat.wom.infrastructure.persistence.repo.OrderJpaRepository;
import com.cat.wom.infrastructure.persistence.repo.OrderStepJpaRepository;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Adapter for the order aggregate.
 *
 * <p>Items and steps are immutable after creation in this phase: the legacy
 * documents do not define how an item is amended or resumed (CLR-13/CLR-14), so
 * only the order status changes. Any attempt to save an already persisted order
 * therefore updates status and relies on the {@code @Version} column for
 * optimistic locking.
 */
@Component
public class OrderAdapter implements OrderRepository {

    private final OrderJpaRepository orders;
    private final OrderItemJpaRepository items;
    private final OrderStepJpaRepository steps;

    public OrderAdapter(OrderJpaRepository orders, OrderItemJpaRepository items, OrderStepJpaRepository steps) {
        this.orders = orders;
        this.items = items;
        this.steps = steps;
    }

    @Override
    @Transactional
    public Order save(Order order) {
        try {
            if (order.orderId() == null) {
                return insert(order);
            }
            OrderEntity entity = orders.findById(order.orderId())
                    .orElseThrow(() -> new NotFoundException("Order", order.orderId()));
            entity.applyStatus(order.status().name(), order.updatedAt());
            orders.saveAndFlush(entity);
            return toDomain(entity, loadItems(entity.getOrderId()));
        } catch (OptimisticLockingFailureException conflict) {
            throw new ConflictException("the order was updated by someone else; reload and retry");
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Order> findById(long orderId) {
        return orders.findById(orderId).map(entity -> toDomain(entity, loadItems(orderId)));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Order> findByIdempotencyKey(String idempotencyKey) {
        return orders.findByIdempotencyKey(idempotencyKey)
                .map(entity -> toDomain(entity, loadItems(entity.getOrderId())));
    }

    private Order insert(Order order) {
        OrderEntity entity = orders.save(OrderEntity.received(order.correlationId(), order.idempotencyKey(),
                order.sourceSystem(), order.businessCode(), order.callType(), order.status().name(),
                order.submittedAt()));

        List<OrderItem> savedItems = new ArrayList<>();
        for (OrderItem item : order.items()) {
            OrderItemEntity itemEntity = items.save(OrderItemEntity.of(entity.getOrderId(), item.itemType(),
                    item.legacyItemId(), item.sequence(), item.status().name()));
            List<OrderStep> savedSteps = new ArrayList<>();
            for (OrderStep step : item.steps()) {
                OrderStepEntity stepEntity = steps.save(OrderStepEntity.of(itemEntity.getOrderItemId(),
                        step.sequence(), step.targetSystem(), step.operation(), step.status().name()));
                savedSteps.add(toDomain(stepEntity));
            }
            savedItems.add(toDomain(itemEntity, savedSteps));
        }
        return toDomain(entity, savedItems);
    }

    private List<OrderItem> loadItems(long orderId) {
        return items.findByOrderIdOrderBySequenceAsc(orderId).stream()
                .map(item -> toDomain(item, steps.findByOrderItemIdOrderBySequenceAsc(item.getOrderItemId())
                        .stream().map(OrderAdapter::toDomain).toList()))
                .toList();
    }

    private static Order toDomain(OrderEntity entity, List<OrderItem> items) {
        return new Order(entity.getOrderId(), entity.getCorrelationId(), entity.getIdempotencyKey(),
                entity.getSourceSystem(), entity.getBusinessCode(), entity.getCallType(),
                OrderStatus.valueOf(entity.getStatus()), entity.getVersion(), entity.getSubmittedAt(),
                entity.getUpdatedAt(), items);
    }

    private static OrderItem toDomain(OrderItemEntity entity, List<OrderStep> steps) {
        return new OrderItem(entity.getOrderItemId(), entity.getOrderId(), entity.getItemType(),
                entity.getLegacyItemId(), entity.getSequence(), ItemStatus.valueOf(entity.getStatus()),
                entity.getExternalReference(), steps);
    }

    private static OrderStep toDomain(OrderStepEntity entity) {
        return new OrderStep(entity.getOrderStepId(), entity.getOrderItemId(), entity.getSequence(),
                entity.getTargetSystem(), entity.getOperation(), StepStatus.valueOf(entity.getStatus()),
                entity.getAttemptCount(), entity.getLastErrorCode());
    }
}
