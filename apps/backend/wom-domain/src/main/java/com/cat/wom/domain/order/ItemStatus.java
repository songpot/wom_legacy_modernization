package com.cat.wom.domain.order;

/** Technical per-item state; independent from {@link OrderStatus}. */
public enum ItemStatus {

    PENDING,
    IN_PROGRESS,
    WAITING_EXTERNAL,
    SUCCEEDED,
    FAILED,
    SKIPPED,
    MANUAL_REVIEW;

    public boolean isTerminal() {
        return this == SUCCEEDED || this == FAILED || this == SKIPPED;
    }
}
