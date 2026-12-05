package com.cat.wom.infrastructure.integration.soap;

/**
 * What the parser could establish about a response. A response without an
 * explicit result code is NOT treated as success: its shape is unverified.
 */
public record ParsedSoapResponse(
        Kind kind,
        String resultElement,
        String businessCode,
        String faultCode,
        String faultMessage) {

    public enum Kind {
        SUCCESS,
        BUSINESS_ERROR,
        SOAP_FAULT,
        MALFORMED,
        UNEXPECTED_STRUCTURE
    }

    public static ParsedSoapResponse malformed() {
        return new ParsedSoapResponse(Kind.MALFORMED, null, null, null, "the response is not well-formed XML");
    }
}
