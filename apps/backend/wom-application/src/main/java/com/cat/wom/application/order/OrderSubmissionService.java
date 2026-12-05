package com.cat.wom.application.order;

import com.cat.wom.application.exception.ValidationException;
import com.cat.wom.application.port.OrderRepository;
import com.cat.wom.application.port.OutboxRepository;
import com.cat.wom.domain.order.ItemStatus;
import com.cat.wom.domain.order.Order;
import com.cat.wom.domain.order.OrderItem;
import com.cat.wom.domain.order.OutboxEvent;
import com.cat.wom.domain.order.OrderStep;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Records an order locally.
 *
 * <p>This use case performs NO external call and no charging, subscriber or
 * ownership decision. It validates the shape of the request, de-duplicates by
 * idempotency key and stores the order, its items/steps and the outbox intent in
 * one transaction.
 */
@Service
public class OrderSubmissionService {

    public static final String AGGREGATE_TYPE = "ORDER";
    public static final String EVENT_ORDER_RECEIVED = "ORDER_RECEIVED";

    private final OrderRepository orders;
    private final OutboxRepository outbox;

    public OrderSubmissionService(OrderRepository orders, OutboxRepository outbox) {
        this.orders = orders;
        this.outbox = outbox;
    }

    @Transactional
    public OrderSubmission submit(SubmitOrderCommand command) {
        if (command == null) {
            throw new ValidationException("command is required");
        }
        if (command.items().isEmpty()) {
            throw new ValidationException("an order needs at least one item");
        }
        String idempotencyKey = command.idempotencyKey() == null || command.idempotencyKey().isBlank()
                ? UUID.randomUUID().toString()
                : command.idempotencyKey().trim();
        String correlationId = command.correlationId() == null || command.correlationId().isBlank()
                ? Order.newCorrelationId()
                : command.correlationId().trim();

        Optional<Order> existing = orders.findByIdempotencyKey(idempotencyKey);
        if (existing.isPresent()) {
            return new OrderSubmission(existing.get(), true);
        }

        Instant now = Instant.now();
        Order order = Order.received(correlationId, idempotencyKey, command.sourceSystem(),
                command.businessCode(), command.callType(), now);

        List<OrderItem> items = new ArrayList<>();
        int itemSequence = 1;
        for (SubmitOrderCommand.Item requested : command.items()) {
            if (requested.steps().isEmpty()) {
                throw new ValidationException("item " + itemSequence + " has no integration step");
            }
            List<OrderStep> steps = new ArrayList<>();
            int stepSequence = 1;
            for (SubmitOrderCommand.Step requestedStep : requested.steps()) {
                steps.add(OrderStep.pending(stepSequence++, requestedStep.targetSystem().name(),
                        requestedStep.operation()));
            }
            OrderItem item = OrderItem.pending(itemSequence++, requested.itemType(), requested.legacyItemId())
                    .withSteps(steps);
            items.add(item);
        }

        Order saved = orders.save(order.withItems(items));
        outbox.append(OutboxEvent.pending(AGGREGATE_TYPE, saved.orderId(), EVENT_ORDER_RECEIVED,
                payload(saved), now));
        return new OrderSubmission(saved, false);
    }

    private static String payload(Order order) {
        return "{\"orderId\":" + order.orderId()
                + ",\"idempotencyKey\":\"" + order.idempotencyKey() + "\""
                + ",\"itemCount\":" + order.items().size()
                + ",\"itemStatus\":\"" + ItemStatus.PENDING.name() + "\"}";
    }
}
