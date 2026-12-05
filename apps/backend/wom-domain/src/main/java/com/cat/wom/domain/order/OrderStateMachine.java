package com.cat.wom.domain.order;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * The only place that decides which order transitions are allowed.
 *
 * <p>The table is a technical proposal. Transitions that would need an
 * unverified legacy rule (automatic compensation, automatic resume after a
 * partial failure, automatic retry of a rejected order) are deliberately absent:
 * see {@code documentation/12-integration-foundation/02-order-state-machine.md}
 * and CLR-14/CLR-15/CLR-10.
 */
public final class OrderStateMachine {

    private static final Map<OrderStatus, Set<OrderStatus>> SYSTEM = new EnumMap<>(OrderStatus.class);
    private static final Map<OrderStatus, Set<OrderStatus>> OPERATOR = new EnumMap<>(OrderStatus.class);

    static {
        system(OrderStatus.RECEIVED, OrderStatus.VALIDATING);
        system(OrderStatus.RECEIVED, OrderStatus.CANCELLED);
        system(OrderStatus.VALIDATING, OrderStatus.ACCEPTED);
        system(OrderStatus.VALIDATING, OrderStatus.FAILED);
        system(OrderStatus.VALIDATING, OrderStatus.MANUAL_REVIEW);
        system(OrderStatus.VALIDATING, OrderStatus.CANCELLED);
        system(OrderStatus.ACCEPTED, OrderStatus.IN_PROGRESS);
        system(OrderStatus.ACCEPTED, OrderStatus.MANUAL_REVIEW);
        system(OrderStatus.ACCEPTED, OrderStatus.CANCELLED);
        system(OrderStatus.IN_PROGRESS, OrderStatus.WAITING_EXTERNAL);
        system(OrderStatus.IN_PROGRESS, OrderStatus.COMPLETED);
        system(OrderStatus.IN_PROGRESS, OrderStatus.PARTIALLY_COMPLETED);
        system(OrderStatus.IN_PROGRESS, OrderStatus.FAILED);
        system(OrderStatus.IN_PROGRESS, OrderStatus.MANUAL_REVIEW);
        system(OrderStatus.WAITING_EXTERNAL, OrderStatus.IN_PROGRESS);
        system(OrderStatus.WAITING_EXTERNAL, OrderStatus.COMPLETED);
        system(OrderStatus.WAITING_EXTERNAL, OrderStatus.PARTIALLY_COMPLETED);
        system(OrderStatus.WAITING_EXTERNAL, OrderStatus.FAILED);
        system(OrderStatus.WAITING_EXTERNAL, OrderStatus.MANUAL_REVIEW);
        // A partial success never becomes COMPLETED or FAILED automatically, and is
        // never cancelled automatically: that would need a compensation rule (CLR-14).
        system(OrderStatus.PARTIALLY_COMPLETED, OrderStatus.MANUAL_REVIEW);
        system(OrderStatus.MANUAL_REVIEW, OrderStatus.IN_PROGRESS);
        system(OrderStatus.MANUAL_REVIEW, OrderStatus.FAILED);

        // Operator-only transitions: resuming a partial order must be an explicit,
        // audited decision, never an automatic retry.
        operator(OrderStatus.PARTIALLY_COMPLETED, OrderStatus.IN_PROGRESS);
        operator(OrderStatus.PARTIALLY_COMPLETED, OrderStatus.WAITING_EXTERNAL);
        operator(OrderStatus.MANUAL_REVIEW, OrderStatus.IN_PROGRESS);
        operator(OrderStatus.MANUAL_REVIEW, OrderStatus.CANCELLED);
        operator(OrderStatus.MANUAL_REVIEW, OrderStatus.FAILED);
    }

    private OrderStateMachine() {
    }

    private static void system(OrderStatus from, OrderStatus to) {
        SYSTEM.computeIfAbsent(from, key -> EnumSet.noneOf(OrderStatus.class)).add(to);
    }

    private static void operator(OrderStatus from, OrderStatus to) {
        OPERATOR.computeIfAbsent(from, key -> EnumSet.noneOf(OrderStatus.class)).add(to);
    }

    public static boolean canTransition(OrderStatus from, OrderStatus to, TransitionTrigger trigger) {
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(to, "to");
        Objects.requireNonNull(trigger, "trigger");
        Map<OrderStatus, Set<OrderStatus>> table = trigger == TransitionTrigger.SYSTEM ? SYSTEM : OPERATOR;
        Set<OrderStatus> targets = table.get(from);
        if (targets != null && targets.contains(to)) {
            return true;
        }
        // An operator may perform anything the system may perform.
        if (trigger == TransitionTrigger.OPERATOR) {
            Set<OrderStatus> automatic = SYSTEM.get(from);
            return automatic != null && automatic.contains(to);
        }
        return false;
    }

    public static void requireTransition(OrderStatus from, OrderStatus to, TransitionTrigger trigger) {
        if (!canTransition(from, to, trigger)) {
            throw new IllegalOrderTransitionException(from, to, trigger);
        }
    }

    /**
     * Retry eligibility of an order. Only an order that is still waiting for an
     * external answer can be retried, and the retry policy itself (count, delay,
     * backoff) is configuration owned by the outbox, not by this state machine.
     */
    public static boolean isRetryEligible(OrderStatus status) {
        return status == OrderStatus.WAITING_EXTERNAL || status == OrderStatus.IN_PROGRESS;
    }

    public static Set<OrderStatus> allowedTargets(OrderStatus from, TransitionTrigger trigger) {
        EnumSet<OrderStatus> result = EnumSet.noneOf(OrderStatus.class);
        Set<OrderStatus> own = (trigger == TransitionTrigger.SYSTEM ? SYSTEM : OPERATOR).get(from);
        if (own != null) {
            result.addAll(own);
        }
        if (trigger == TransitionTrigger.OPERATOR) {
            Set<OrderStatus> automatic = SYSTEM.get(from);
            if (automatic != null) {
                result.addAll(automatic);
            }
        }
        return result;
    }
}
