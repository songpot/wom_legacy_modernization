package com.cat.wom.domain.order;

/**
 * One integration step of an item, targeting one external system.
 *
 * <p>{@code operation} is the documented SOAP operation name (for example
 * {@code SubActivation}); it is data, never a Java class or XML type.
 */
public record OrderStep(
        Long orderStepId,
        Long orderItemId,
        int sequence,
        String targetSystem,
        String operation,
        StepStatus status,
        int attemptCount,
        String lastErrorCode) {

    public OrderStep {
        if (sequence < 1) {
            throw new IllegalArgumentException("sequence must be >= 1");
        }
        if (targetSystem == null || targetSystem.isBlank()) {
            throw new IllegalArgumentException("targetSystem is required");
        }
        if (operation == null || operation.isBlank()) {
            throw new IllegalArgumentException("operation is required");
        }
        if (status == null) {
            throw new IllegalArgumentException("status is required");
        }
        if (attemptCount < 0) {
            throw new IllegalArgumentException("attemptCount must be >= 0");
        }
    }

    public static OrderStep pending(int sequence, String targetSystem, String operation) {
        return new OrderStep(null, null, sequence, targetSystem, operation, StepStatus.PENDING, 0, null);
    }
}
