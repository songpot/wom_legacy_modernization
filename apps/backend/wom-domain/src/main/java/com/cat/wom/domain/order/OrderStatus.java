package com.cat.wom.domain.order;

/**
 * Technical order states proposed for the new integration foundation.
 *
 * <p>These names are NOT legacy states: the legacy order-status vocabulary was
 * not present in the reviewed materials (see
 * {@code documentation/12-integration-foundation/02-order-state-machine.md}).
 * They are therefore classified TECHNICAL_DESIGN and must not be presented to a
 * legacy system as its own status values.
 */
public enum OrderStatus {

    /** The order was recorded; nothing has been validated yet. */
    RECEIVED,
    /** Local validation of items and mandatory fields is running. */
    VALIDATING,
    /** Validation passed and the order may be handed to an external system. */
    ACCEPTED,
    /** Work has started locally (steps are being prepared or dispatched). */
    IN_PROGRESS,
    /** Waiting for an external system answer. No local progress is possible. */
    WAITING_EXTERNAL,
    /** Some items finished, at least one did not, and the outcome is not final. */
    PARTIALLY_COMPLETED,
    /** Every item finished successfully. Terminal. */
    COMPLETED,
    /** The order cannot continue without a new decision. Terminal in this design. */
    FAILED,
    /** The order was abandoned before any external effect. Terminal. */
    CANCELLED,
    /** A human must decide; automation is stopped. */
    MANUAL_REVIEW;

    public boolean isTerminal() {
        return this == COMPLETED || this == FAILED || this == CANCELLED;
    }

    /** Statuses from which no automatic progress is allowed. */
    public boolean requiresOperator() {
        return this == MANUAL_REVIEW || this == PARTIALLY_COMPLETED;
    }
}
