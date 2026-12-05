package com.cat.wom.application.integration;

/**
 * Transport-neutral result of a SOAP call.
 *
 * <p>An HTTP 200 is NOT success by itself: the adapter must have parsed an
 * explicit business result before {@link Outcome#SUCCESS} is returned. Raw
 * response bodies are not part of this record: they may contain subscriber data
 * and are only retained by an approved evidence mechanism.
 */
public record SoapCallResult(
        Outcome outcome,
        Integer httpStatus,
        String businessCode,
        String faultCode,
        String faultMessage) {

    public enum Outcome {
        SUCCESS,
        BUSINESS_ERROR,
        SOAP_FAULT,
        /** The connection could not be established; the peer never saw the request. */
        CONNECT_TIMEOUT,
        /** The request was sent but no response arrived: the remote may have accepted it. */
        READ_TIMEOUT,
        /** Transport failure with unknown acceptance semantics. */
        TRANSPORT_ERROR,
        HTTP_ERROR,
        MALFORMED_RESPONSE,
        UNEXPECTED_STRUCTURE,
        CONTRACT_NOT_VERIFIED,
        PERMANENT_CONFIGURATION
    }

    public static SoapCallResult success(int httpStatus, String businessCode) {
        return new SoapCallResult(Outcome.SUCCESS, httpStatus, businessCode, null, null);
    }

    public static SoapCallResult businessError(int httpStatus, String businessCode, String message) {
        return new SoapCallResult(Outcome.BUSINESS_ERROR, httpStatus, businessCode, null, message);
    }

    public static SoapCallResult soapFault(int httpStatus, String faultCode, String faultMessage) {
        return new SoapCallResult(Outcome.SOAP_FAULT, httpStatus, null, faultCode, faultMessage);
    }

    public static SoapCallResult transportError(String message) {
        return new SoapCallResult(Outcome.TRANSPORT_ERROR, null, null, null, message);
    }

    public static SoapCallResult contractNotVerified(String reason) {
        return new SoapCallResult(Outcome.CONTRACT_NOT_VERIFIED, null, null, null, reason);
    }

    public static SoapCallResult of(Outcome outcome, String message) {
        return new SoapCallResult(outcome, null, null, null, message);
    }

    /** Stable error code recorded on the attempt and the outbox row. */
    public String errorCode() {
        return switch (outcome) {
            case SUCCESS -> null;
            case BUSINESS_ERROR -> businessCode == null ? "BUSINESS_ERROR" : businessCode;
            case SOAP_FAULT -> faultCode == null ? "SOAP_FAULT" : "FAULT_" + faultCode;
            case HTTP_ERROR -> "HTTP_" + (httpStatus == null ? "ERROR" : httpStatus);
            default -> outcome.name();
        };
    }
}
