package com.cat.wom.application.integration;

import java.util.List;

/**
 * One SOAP operation to invoke. The application layer describes WHAT to call;
 * the infrastructure module owns how the XML looks and how it travels.
 *
 * <p>{@code fields} are already-verified data values only. The application never
 * adds undocumented business fields; when a mandatory value is unknown the
 * caller must stop and raise a clarification instead of sending a guess.
 */
public record SoapCallRequest(
        String endpointPort,
        String operation,
        String correlationId,
        List<Field> fields,
        String idempotencyKey) {

    public SoapCallRequest(String endpointPort, String operation, String correlationId, List<Field> fields) {
        this(endpointPort, operation, correlationId, fields, null);
    }

    public SoapCallRequest {
        if (endpointPort == null || endpointPort.isBlank()) {
            throw new IllegalArgumentException("endpointPort is required");
        }
        if (operation == null || operation.isBlank()) {
            throw new IllegalArgumentException("operation is required");
        }
        fields = fields == null ? List.of() : List.copyOf(fields);
    }

    /** A field with its explicit XML namespace and element order. */
    public record Field(String namespaceUri, String name, String value) {
        public Field {
            if (namespaceUri == null || namespaceUri.isBlank()) {
                throw new IllegalArgumentException("namespaceUri is required");
            }
            if (name == null || name.isBlank()) {
                throw new IllegalArgumentException("field name is required");
            }
        }
    }
}
