package com.cat.wom.infrastructure.integration.soap;

import com.cat.wom.application.integration.SoapCallRequest;
import com.cat.wom.application.integration.SoapCallResult;
import com.cat.wom.application.integration.SoapOperationClient;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;

/**
 * SOAP 1.1 over HTTP POST.
 *
 * <p>Registered only when {@code app.integration.soap.enabled=true}. It logs
 * nothing about the payload: request and response bodies can contain subscriber
 * data. Only the outcome, status and duration belong in logs.
 */
public class SoapHttpTransport implements SoapOperationClient {

    private final HttpClient client;
    private final SoapEnvelopeWriter writer;
    private final SoapResponseParser parser;
    private final SoapIntegrationProperties properties;

    public SoapHttpTransport(HttpClient client, SoapEnvelopeWriter writer, SoapResponseParser parser,
                             SoapIntegrationProperties properties) {
        if (properties.getBaseUrl() == null || properties.getBaseUrl().isBlank()) {
            throw new IllegalStateException("app.integration.soap.base-url is required when SOAP is enabled");
        }
        this.client = client;
        this.writer = writer;
        this.parser = parser;
        this.properties = properties;
    }

    @Override
    public SoapCallResult call(SoapCallRequest request) {
        URI uri;
        try {
            String port = request.endpointPort().replace("?wsdl", "");
            uri = URI.create(properties.getBaseUrl().replaceAll("/+$", "") + "/" + port);
        } catch (IllegalArgumentException invalid) {
            return SoapCallResult.contractNotVerified("invalid SOAP endpoint");
        }

        HttpRequest httpRequest = HttpRequest.newBuilder(uri)
                .timeout(properties.getReadTimeout())
                .header("Content-Type", "text/xml; charset=UTF-8")
                .header("SOAPAction", "\"" + request.operation() + "\"")
                .POST(HttpRequest.BodyPublishers.ofString(writer.write(request, properties.style())))
                .build();

        try {
            HttpResponse<String> response = client.send(httpRequest, HttpResponse.BodyHandlers.ofString());
            return parser.toResult(response.body(), response.statusCode());
        } catch (HttpTimeoutException timeout) {
            return SoapCallResult.transportError("TIMEOUT");
        } catch (IOException io) {
            return SoapCallResult.transportError("TRANSPORT_FAILURE");
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            return SoapCallResult.transportError("INTERRUPTED");
        }
    }
}
