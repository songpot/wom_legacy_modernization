package com.cat.wom.domain.order;

/** Technical state of one integration step inside an order item. */
public enum StepStatus {

    PENDING,
    IN_PROGRESS,
    WAITING_EXTERNAL,
    SUCCEEDED,
    FAILED,
    SKIPPED;

    public boolean isTerminal() {
        return this == SUCCEEDED || this == FAILED || this == SKIPPED;
    }
}
