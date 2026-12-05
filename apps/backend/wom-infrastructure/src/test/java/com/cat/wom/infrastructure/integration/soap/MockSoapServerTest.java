package com.cat.wom.infrastructure.integration.soap;

import com.cat.wom.application.integration.SoapCallRequest;
import com.cat.wom.application.integration.SoapCallResult;
import com.sun.net.httpserver.HttpExchange;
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
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Exercises the transport against a local mock SOAP server only.
 * No real CBS/OCS/HLR/SCG endpoint is contacted.
 */
class MockSoapServerTest {

    private HttpServer server;
    private SoapIntegrationProperties properties;
    private SoapHttpTransport transport;
    private final AtomicReference<String> lastBody = new AtomicReference<>();

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/cat_wom/services/ok", exchange -> respond(exchange, 200, """
                <soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/">
                  <soapenv:Body>
                    <bcs:Result xmlns:bcs="http://www.huawei.com/bme/cbsinterface/bcservices">
                      <ReturnCode>0</ReturnCode>
                    </bcs:Result>
                  </soapenv:Body>
                </soapenv:Envelope>
                """));
        server.createContext("/cat_wom/services/fault", exchange -> respond(exchange, 500, """
                <soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/">
                  <soapenv:Body>
                    <soapenv:Fault>
                      <faultcode>soapenv:Server</faultcode>
                      <faultstring>Backend unavailable</faultstring>
                    </soapenv:Fault>
                  </soapenv:Body>
                </soapenv:Envelope>
                """));
        server.start();

        properties = new SoapIntegrationProperties();
        properties.setBaseUrl("http://127.0.0.1:" + server.getAddress().getPort() + "/cat_wom/services");
        properties.setReadTimeout(Duration.ofSeconds(2));
        transport = new SoapHttpTransport(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(2)).build(),
                new SoapEnvelopeWriter(), new SoapResponseParser(), properties);
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    private void respond(HttpExchange exchange, int status, String body) throws IOException {
        lastBody.set(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "text/xml; charset=UTF-8");
        exchange.sendResponseHeaders(status, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }

    private static SoapCallRequest request(String port) {
        return new SoapCallRequest(port, "SubActivation", "corr-1",
                List.of(new SoapCallRequest.Field("http://www.huawei.com/bme/cbsinterface/bcservices",
                        "PrimaryIdentity", "SYNTHETIC-0001")));
    }

    @Test
    void postsTheEnvelopeAndReadsTheBusinessResult() {
        SoapCallResult result = transport.call(request("ok"));

        assertThat(result.outcome()).isEqualTo(SoapCallResult.Outcome.SUCCESS);
        assertThat(lastBody.get()).contains("<bcs:SubActivation>", "SYNTHETIC-0001");
    }

    @Test
    void mapsAhttpErrorFaultToSoapFaultRatherThanTransportError() {
        SoapCallResult result = transport.call(request("fault"));

        assertThat(result.outcome()).isEqualTo(SoapCallResult.Outcome.SOAP_FAULT);
        assertThat(result.faultMessage()).contains("Backend unavailable");
    }

    @Test
    void reportsATransportErrorWhenNothingListens() {
        SoapIntegrationProperties dead = new SoapIntegrationProperties();
        dead.setBaseUrl("http://127.0.0.1:1/cat_wom/services");
        dead.setReadTimeout(Duration.ofMillis(300));
        SoapHttpTransport failing = new SoapHttpTransport(
                HttpClient.newBuilder().connectTimeout(Duration.ofMillis(300)).build(),
                new SoapEnvelopeWriter(), new SoapResponseParser(), dead);

        assertThat(failing.call(request("ok")).outcome())
                .isEqualTo(SoapCallResult.Outcome.TRANSPORT_ERROR);
    }
}
