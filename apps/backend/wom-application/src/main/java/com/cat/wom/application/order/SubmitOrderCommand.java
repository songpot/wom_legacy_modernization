package com.cat.wom.application.order;

import java.util.List;

/**
 * A request to record an order. Nothing here is sent to an external system: the
 * command only creates local state plus an outbox row.
 *
 * <p>{@code items[].legacyItemId} is optional because the documents disagree on
 * the OrderItemId values (CLR-13).
 */
public record SubmitOrderCommand(
        String sourceSystem,
        String businessCode,
        String callType,
        String idempotencyKey,
        String correlationId,
        List<Item> items) {

    public enum TargetSystem {
        OCS,
        PROVISIONING,
        HLR,
        SCG
    }

    public record Item(String itemType, Long legacyItemId, List<Step> steps) {
        public Item {
            steps = steps == null ? List.of() : List.copyOf(steps);
        }
    }

    public record Step(TargetSystem targetSystem, String operation) {
    }

    public SubmitOrderCommand {
        items = items == null ? List.of() : List.copyOf(items);
    }
}
