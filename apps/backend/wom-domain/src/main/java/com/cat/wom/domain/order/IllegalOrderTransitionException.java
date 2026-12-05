package com.cat.wom.domain.order;

/** Raised when a caller tries a transition the state machine does not allow. */
public class IllegalOrderTransitionException extends RuntimeException {

    public IllegalOrderTransitionException(OrderStatus from, OrderStatus to, TransitionTrigger trigger) {
        super("transition " + from + " -> " + to + " is not allowed for " + trigger);
    }
}
