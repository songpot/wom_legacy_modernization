package com.cat.wom.domain.order;

import java.time.Instant;

/**
 * One transport attempt against an external system. It stores outcome metadata
 * only: never the SOAP payload, credentials or subscriber data.
 */
public record IntegrationAttempt(
        Long attemptId,
        long orderStepId,
        int attemptNo,
        Instant startedAt,
        Instant finishedAt,
        Outcome outcome,
        String errorCode,
        String correlationId) {

    public enum Outcome {
        SUCCEEDED,
        SOAP_FAULT,
        BUSINESS_ERROR,
        TRANSPORT_ERROR,
        CONTRACT_NOT_VERIFIED
    }

    public IntegrationAttempt {
        if (attemptNo < 1) {
            throw new IllegalArgumentException("attemptNo must be >= 1");
        }
        if (startedAt == null || outcome == null) {
            throw new IllegalArgumentException("startedAt and outcome are required");
        }
        if (finishedAt != null && finishedAt.isBefore(startedAt)) {
            throw new IllegalArgumentException("finishedAt must not be before startedAt");
        }
        if (errorCode != null && errorCode.length() > 60) {
            throw new IllegalArgumentException("errorCode is too long");
        }
    }
}
