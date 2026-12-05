package com.cat.wom.application.integration;

/**
 * Application port for calling a legacy SOAP operation.
 *
 * <p>The only shipped implementation in this sprint is a refusing transport:
 * the WSDL/XSD, authentication, error catalog and timeouts are still
 * NEED_CLARIFICATION (API-DOC-CLR-03/08/09/20), so no real endpoint is ever
 * called by the application.
 */
public interface SoapOperationClient {

    SoapCallResult call(SoapCallRequest request);
}
