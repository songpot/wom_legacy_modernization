package com.cat.wom.application.order;

import com.cat.wom.application.integration.SoapCallResult;

import java.time.Instant;

/**
 * How a delivered outbox event ended. The dispatcher translates this into an
 * outbox ack, so the worker never guesses from exceptions.
 */
public record OrderDeliveryResult(
        Kind kind,
        String errorCode,
        String detail,
        Instant nextAttemptAt,
        long durationMillis) {

    public enum Kind {
        /** Every step succeeded; the order is COMPLETED. */
        DELIVERED,
        /** The order was already COMPLETED: no second remote call was made. */
        ALREADY_COMPLETED,
        /** A retryable transport failure; the outbox should reschedule. */
        RETRY,
        /** The remote system rejected the request; no automatic retry. */
        BUSINESS_REJECTED,
        /** Technical outcome that needs a human (fault, bad structure, config). */
        MANUAL_REVIEW
    }

    public static OrderDeliveryResult delivered(long durationMillis) {
        return new OrderDeliveryResult(Kind.DELIVERED, null, null, null, durationMillis);
    }

    public static OrderDeliveryResult alreadyCompleted(long durationMillis) {
        return new OrderDeliveryResult(Kind.ALREADY_COMPLETED, "DUPLICATE_SUPPRESSED",
                "the order was already completed", null, durationMillis);
    }

    public static OrderDeliveryResult retry(String errorCode, String detail, Instant nextAttemptAt,
                                            long durationMillis) {
        return new OrderDeliveryResult(Kind.RETRY, errorCode, detail, nextAttemptAt, durationMillis);
    }

    public static OrderDeliveryResult businessRejected(String errorCode, String detail, long durationMillis) {
        return new OrderDeliveryResult(Kind.BUSINESS_REJECTED, errorCode, detail, null, durationMillis);
    }

    public static OrderDeliveryResult manualReview(String errorCode, String detail, long durationMillis) {
        return new OrderDeliveryResult(Kind.MANUAL_REVIEW, errorCode, detail, null, durationMillis);
    }

    /**
     * Retry classification. A technical transport failure may be retried; a
     * business rejection, SOAP fault, unverified structure or configuration error
     * never is. A read timeout is an UNKNOWN outcome (the remote may have
     * accepted the request) and is retried only under the at-least-once contract.
     */
    public static Kind classify(SoapCallResult.Outcome outcome) {
        return switch (outcome) {
            case SUCCESS -> Kind.DELIVERED;
            case BUSINESS_ERROR -> Kind.BUSINESS_REJECTED;
            case CONNECT_TIMEOUT, READ_TIMEOUT, TRANSPORT_ERROR -> Kind.RETRY;
            default -> Kind.MANUAL_REVIEW;
        };
    }

    public static Kind classify(SoapCallResult result) {
        if (result.outcome() == SoapCallResult.Outcome.HTTP_ERROR && result.httpStatus() != null) {
            int status = result.httpStatus();
            return status == 408 || status == 429 || status >= 500 ? Kind.RETRY : Kind.MANUAL_REVIEW;
        }
        return classify(result.outcome());
    }
}
