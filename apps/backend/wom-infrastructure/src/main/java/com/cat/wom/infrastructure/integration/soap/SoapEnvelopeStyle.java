package com.cat.wom.infrastructure.integration.soap;

/**
 * Explicit namespace/prefix pair for one SOAP message. Prefixes are declared on
 * the envelope so the wire format matches what the partner expects; they are
 * configuration, not constants hidden in domain code.
 */
public record SoapEnvelopeStyle(
        String envelopeNamespace,
        String envelopePrefix,
        String operationNamespace,
        String operationPrefix) {

    public SoapEnvelopeStyle {
        if (envelopeNamespace == null || envelopePrefix == null
                || operationNamespace == null || operationPrefix == null) {
            throw new IllegalArgumentException("every SOAP namespace and prefix is required");
        }
    }
}
