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
        CONTRACT_NOT_VERIFIED,
        /** The peer was never reached, so it cannot have accepted the request. */
        CONNECT_TIMEOUT,
        /** Sent, but the response was lost: the remote may have accepted it. */
        READ_TIMEOUT,
        HTTP_ERROR,
        MALFORMED_RESPONSE,
        UNEXPECTED_STRUCTURE,
        PERMANENT_CONFIGURATION,
        /** A duplicate delivery was suppressed locally instead of calling out again. */
        DUPLICATE_SUPPRESSED,
        INTERNAL_ERROR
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
