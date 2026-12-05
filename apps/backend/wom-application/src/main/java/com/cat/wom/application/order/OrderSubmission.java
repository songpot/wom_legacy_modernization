package com.cat.wom.application.order;

import com.cat.wom.domain.order.Order;

/** Result of a submission. {@code duplicate} is true when the idempotency key was already known. */
public record OrderSubmission(Order order, boolean duplicate) {
}
