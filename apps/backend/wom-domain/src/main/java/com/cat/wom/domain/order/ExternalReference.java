package com.cat.wom.domain.order;

/**
 * Identifier that an external system returned for an order (for example a CBS
 * transaction id). The legacy documents do not define these names, so
 * {@code referenceType} is free text defined by the adapter, never a hardcoded
 * vendor constant in the domain.
 */
public record ExternalReference(
        Long externalReferenceId,
        long orderId,
        String referenceType,
        String referenceValue) {

    public ExternalReference {
        if (referenceType == null || referenceType.isBlank()) {
            throw new IllegalArgumentException("referenceType is required");
        }
        if (referenceValue == null || referenceValue.isBlank()) {
            throw new IllegalArgumentException("referenceValue is required");
        }
        if (referenceType.length() > 60 || referenceValue.length() > 120) {
            throw new IllegalArgumentException("external reference is too long");
        }
    }
}
