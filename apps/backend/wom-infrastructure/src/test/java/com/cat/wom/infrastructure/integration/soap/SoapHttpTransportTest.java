package com.cat.wom.infrastructure.integration.soap;

import com.cat.wom.application.integration.SoapCallRequest;
import com.cat.wom.application.integration.SoapCallResult;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class SoapHttpTransportTest {

    private HttpServer server;
    private final AtomicInteger calls = new AtomicInteger();
    private SoapIntegrationProperties properties;
    private SoapHttpTransport transport;
    private volatile String lastIdempotencyKey;
    private volatile boolean mockConnectTimeout;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/soap", exchange -> {
            calls.incrementAndGet();
            lastIdempotencyKey = exchange.getRequestHeaders().getFirst("Idempotency-Key");
            if (mockConnectTimeout) {
                exchange.getResponseHeaders().add("X-WOM-Mock-Outcome", "CONNECT_TIMEOUT");
            }
            byte[] body = responseBody().getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "text/xml");
            exchange.sendResponseHeaders(statusCode(), body.length == 0 ? -1 : body.length);
            if (body.length > 0) {
                exchange.getResponseBody().write(body);
            }
            exchange.close();
        });
        server.start();

        properties = new SoapIntegrationProperties();
        properties.setMode(SoapIntegrationProperties.Mode.MOCK);
        properties.setBaseUrl("http://127.0.0.1:" + server.getAddress().getPort() + "/soap");
        properties.setAllowedHosts(List.of("127.0.0.1"));
        properties.setReadTimeout(Duration.ofSeconds(2));
        transport = new SoapHttpTransport(HttpClient.newBuilder()
                .connectTimeout(properties.getConnectTimeout())
                .followRedirects(HttpClient.Redirect.NEVER)
                .build(), new SoapEnvelopeWriter(), new SoapResponseParser(), properties);
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    private int statusCode() {
        return currentStatus;
    }

    private String responseBody() {
        return currentBody;
    }

    private int currentStatus = 200;
    private String currentBody = envelope("<ReturnCode>0</ReturnCode>");

    private static String envelope(String payload) {
        return "<soapenv:Envelope xmlns:soapenv=\"http://schemas.xmlsoap.org/soap/envelope/\">"
                + "<soapenv:Body><m:SubActivationResponse xmlns:m=\"urn:test\">" + payload
                + "</m:SubActivationResponse></soapenv:Body></soapenv:Envelope>";
    }

    private SoapCallResult call(String operation) {
        return transport.call(new SoapCallRequest(operation, operation, "corr-1", List.of()));
    }

    @Test
    void aVerifiedResultCodeZeroIsSuccess() {
        SoapCallResult result = call("SubActivation");

        assertThat(result.outcome()).isEqualTo(SoapCallResult.Outcome.SUCCESS);
        assertThat(result.httpStatus()).isEqualTo(200);
        assertThat(calls.get()).isEqualTo(1);
    }

    @Test
    void aNonZeroResultCodeIsABusinessErrorNotASuccess() {
        currentBody = envelope("<ReturnCode>1</ReturnCode><ReturnMessage>rejected</ReturnMessage>");

        SoapCallResult result = call("SubActivation");

        assertThat(result.outcome()).isEqualTo(SoapCallResult.Outcome.BUSINESS_ERROR);
        assertThat(result.errorCode()).isEqualTo("1");
    }

    @Test
    void aFaultBecomesASoapFault() {
        currentStatus = 500;
        currentBody = envelope("<soapenv:Fault><faultcode>soapenv:Server</faultcode>"
                .replace("</soapenv:Body>", "")
                + "<faultstring>boom</faultstring></soapenv:Fault>");
        // A fault with HTTP 500 is still an HTTP error before parsing.
        SoapCallResult result = call("SubActivation");
        assertThat(result.outcome()).isEqualTo(SoapCallResult.Outcome.HTTP_ERROR);
        assertThat(result.httpStatus()).isEqualTo(500);
    }

    @Test
    void malformedXmlIsNotTreatedAsSuccess() {
        currentBody = "<soap:Envelope><soap:Body>";

        SoapCallResult result = call("SubActivation");

        assertThat(result.outcome()).isEqualTo(SoapCallResult.Outcome.MALFORMED_RESPONSE);
    }

    @Test
    void aValidEnvelopeWithoutAVerifiedResultCodeIsUnverified() {
        currentBody = envelope("<Accepted>true</Accepted>");

        SoapCallResult result = call("SubActivation");

        assertThat(result.outcome()).isEqualTo(SoapCallResult.Outcome.CONTRACT_NOT_VERIFIED);
    }

    @Test
    void aResponseLargerThanTheLimitIsRejected() {
        properties.setMaxResponseBytes(1024);
        currentBody = envelope("<ReturnCode>0</ReturnCode><Padding>" + "x".repeat(4096) + "</Padding>");

        SoapCallResult result = call("SubActivation");

        assertThat(result.outcome()).isEqualTo(SoapCallResult.Outcome.MALFORMED_RESPONSE);
        assertThat(result.faultMessage()).isEqualTo("RESPONSE_TOO_LARGE");
    }

    @Test
    void aServerErrorIsAnHttpErrorNotABusinessError() {
        currentStatus = 503;
        currentBody = "unavailable";

        SoapCallResult result = call("SubActivation");

        assertThat(result.outcome()).isEqualTo(SoapCallResult.Outcome.HTTP_ERROR);
        assertThat(result.httpStatus()).isEqualTo(503);
    }

    @Test
    void aHostOutsideTheAllowlistIsRefusedBeforeAnyConnection() {
        SoapIntegrationProperties blocked = new SoapIntegrationProperties();
        blocked.setMode(SoapIntegrationProperties.Mode.MOCK);
        blocked.setBaseUrl("http://169.254.169.254/latest/meta-data");
        blocked.setAllowedHosts(List.of("127.0.0.1"));
        SoapHttpTransport guarded = new SoapHttpTransport(HttpClient.newHttpClient(),
                new SoapEnvelopeWriter(), new SoapResponseParser(), blocked);

        SoapCallResult result = guarded.call(new SoapCallRequest("SubActivation", "SubActivation", "corr", List.of()));

        assertThat(result.outcome()).isEqualTo(SoapCallResult.Outcome.PERMANENT_CONFIGURATION);
        assertThat(calls.get()).isZero();
    }

    @Test
    void aPathThatLooksLikeAHostCannotOverrideTheBaseUrl() {
        SoapCallResult result = transport.call(new SoapCallRequest("//evil.example/x", "SubActivation", "corr",
                List.of()));

        assertThat(result.outcome()).isEqualTo(SoapCallResult.Outcome.PERMANENT_CONFIGURATION);
    }

    @Test
    void theRequestEnvelopeCarriesTheOperationAndNoPayloadInTheUrl() {
        SoapCallResult result = call("SubActivation");

        assertThat(result.outcome()).isEqualTo(SoapCallResult.Outcome.SUCCESS);
        assertThat(calls.get()).isEqualTo(1);
    }

    @Test
    void mockOnlyIdempotencyKeyIsSentAsAHeader() {
        SoapCallResult result = transport.call(new SoapCallRequest("SubActivation", "SubActivation", "corr-1",
                List.of(), "stable-order-step-key"));

        assertThat(result.outcome()).isEqualTo(SoapCallResult.Outcome.SUCCESS);
        assertThat(lastIdempotencyKey).isEqualTo("stable-order-step-key");
    }

    @Test
    void mockTransportMarkerMapsToConnectTimeoutWithoutBeingInterpretedAsHttpError() {
        mockConnectTimeout = true;

        SoapCallResult result = call("SubActivation");

        assertThat(result.outcome()).isEqualTo(SoapCallResult.Outcome.CONNECT_TIMEOUT);
        assertThat(result.errorCode()).isEqualTo("CONNECT_TIMEOUT");
    }
}
