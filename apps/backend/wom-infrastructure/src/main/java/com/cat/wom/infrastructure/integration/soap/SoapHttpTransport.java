package com.cat.wom.infrastructure.integration.soap;

import com.cat.wom.application.integration.SoapCallRequest;
import com.cat.wom.application.integration.SoapCallResult;
import com.cat.wom.application.integration.SoapOperationClient;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpConnectTimeoutException;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;

/**
 * SOAP 1.1 over HTTP POST.
 *
 * <p>Registered only for the explicitly configured local mock target. It logs
 * nothing about the payload: request and response
 * bodies can contain subscriber data. Only the outcome, status and duration
 * belong in logs.
 */
public class SoapHttpTransport implements SoapOperationClient {

    private final HttpClient client;
    private final SoapEnvelopeWriter writer;
    private final SoapResponseParser parser;
    private final SoapIntegrationProperties properties;
    private final SoapEndpointGuard guard;
    private final MeterRegistry meters;

    public SoapHttpTransport(HttpClient client, SoapEnvelopeWriter writer, SoapResponseParser parser,
                             SoapIntegrationProperties properties) {
        this(client, writer, parser, properties, new SimpleMeterRegistry());
    }

    public SoapHttpTransport(HttpClient client, SoapEnvelopeWriter writer, SoapResponseParser parser,
                             SoapIntegrationProperties properties, MeterRegistry meters) {
        this.client = client;
        this.writer = writer;
        this.parser = parser;
        this.properties = properties;
        this.guard = new SoapEndpointGuard(properties.getBaseUrl(), properties.getAllowedHosts());
        this.meters = meters;
    }

    @Override
    public SoapCallResult call(SoapCallRequest request) {
        long started = System.nanoTime();
        SoapCallResult result = callInternal(request);
        meters.timer("wom.soap.call.duration").record(java.time.Duration.ofNanos(System.nanoTime() - started));
        meters.counter("wom.soap.call", "outcome", result.outcome().name()).increment();
        return result;
    }

    private SoapCallResult callInternal(SoapCallRequest request) {
        URI uri;
        try {
            String endpoint = request.endpointPort();
            if (properties.getMode() == SoapIntegrationProperties.Mode.MOCK
                    && properties.getMockScenario() != null && !properties.getMockScenario().isBlank()) {
                endpoint += "/" + properties.getMockScenario().trim();
            }
            uri = guard.resolve(endpoint);
        } catch (SoapEndpointGuard.SoapEndpointException invalid) {
            // Configuration problem: never retried, never silently treated as success.
            return SoapCallResult.of(SoapCallResult.Outcome.PERMANENT_CONFIGURATION, invalid.getMessage());
        }

        HttpRequest httpRequest;
        try {
            HttpRequest.Builder requestBuilder = HttpRequest.newBuilder(uri)
                    .timeout(properties.getReadTimeout())
                    .header("Content-Type", "text/xml; charset=UTF-8")
                    .header("SOAPAction", "\"" + request.operation() + "\"");
            if (properties.getMode() == SoapIntegrationProperties.Mode.MOCK
                    && request.idempotencyKey() != null && !request.idempotencyKey().isBlank()) {
                // The mock server demonstrates the consumer idempotency boundary.
                // This is not asserted as a verified legacy SOAP header contract.
                requestBuilder.header("Idempotency-Key", request.idempotencyKey());
            }
            httpRequest = requestBuilder.POST(HttpRequest.BodyPublishers.ofString(
                    writer.write(request, properties.style()))).build();
        } catch (IllegalArgumentException invalid) {
            return SoapCallResult.of(SoapCallResult.Outcome.PERMANENT_CONFIGURATION, "invalid SOAP request");
        }

        try {
            HttpResponse<InputStream> response = client.send(httpRequest, HttpResponse.BodyHandlers.ofInputStream());
            if (properties.getMode() == SoapIntegrationProperties.Mode.MOCK
                    && response.headers().firstValue("X-WOM-Mock-Outcome")
                    .filter("CONNECT_TIMEOUT"::equals).isPresent()) {
                response.body().close();
                return SoapCallResult.of(SoapCallResult.Outcome.CONNECT_TIMEOUT, "MOCK_CONNECT_TIMEOUT");
            }
            String body = readCapped(response.body());
            if (body == null) {
                return SoapCallResult.of(SoapCallResult.Outcome.MALFORMED_RESPONSE, "RESPONSE_TOO_LARGE");
            }
            int status = response.statusCode();
            if (status < 200 || status >= 300) {
                // A SOAP 1.1 fault commonly uses HTTP 500. The body decides whether
                // this is a fault or a plain HTTP failure.
                SoapCallResult parsed = parser.toResult(body, status);
                if (parsed.outcome() == SoapCallResult.Outcome.SOAP_FAULT) {
                    return parsed;
                }
                return new SoapCallResult(SoapCallResult.Outcome.HTTP_ERROR, status, null, null,
                        "the SOAP endpoint answered HTTP " + status);
            }
            return parser.toResult(body, status);
        } catch (HttpConnectTimeoutException timeout) {
            // The connection was never established, so the remote cannot have accepted it.
            return SoapCallResult.of(SoapCallResult.Outcome.CONNECT_TIMEOUT, "TIMEOUT");
        } catch (HttpTimeoutException timeout) {
            // Unknown outcome: the request may have been accepted before the read timed out.
            return SoapCallResult.of(SoapCallResult.Outcome.READ_TIMEOUT, "TIMEOUT");
        } catch (IOException io) {
            return SoapCallResult.of(SoapCallResult.Outcome.TRANSPORT_ERROR, "TRANSPORT_FAILURE");
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            return SoapCallResult.of(SoapCallResult.Outcome.TRANSPORT_ERROR, "INTERRUPTED");
        }
    }

    /** Returns null when the response exceeds the configured limit. */
    private String readCapped(InputStream stream) throws IOException {
        int limit = properties.getMaxResponseBytes();
        try (InputStream body = stream) {
            ByteArrayOutputStream buffer = new ByteArrayOutputStream(Math.min(limit, 8192));
            byte[] chunk = new byte[4096];
            int read;
            while ((read = body.read(chunk)) != -1) {
                if (buffer.size() + read > limit) {
                    return null;
                }
                buffer.write(chunk, 0, read);
            }
            return buffer.toString(StandardCharsets.UTF_8);
        }
    }
}
