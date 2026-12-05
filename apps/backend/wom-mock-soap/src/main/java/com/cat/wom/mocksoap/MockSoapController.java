package com.cat.wom.mocksoap;

import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * Synthetic SOAP scenarios.
 *
 * <p>Path form: {@code /mock-soap/{operation}} uses the configured default
 * scenario; {@code /mock-soap/{operation}/{scenario}} selects one explicitly.
 * The scenarios exist only to exercise the failure matrix; the response codes
 * are invented and must not be read as verified legacy values.
 */
@RestController
@RequestMapping("/mock-soap")
public class MockSoapController {

    private static final Logger log = LoggerFactory.getLogger(MockSoapController.class);

    public static final List<String> SCENARIOS = List.of(
            "success", "fault", "business-error", "http-500", "http-503",
            "connect-timeout", "read-timeout", "malformed", "unexpected",
            "duplicate", "response-lost");

    private final String defaultScenario;
    private final long slowMillis;
    private final AtomicLong requests = new AtomicLong();
    private final ConcurrentMap<String, String> acceptedKeys = new ConcurrentHashMap<>();

    public MockSoapController(@Value("${mock.default-scenario:success}") String defaultScenario,
                              @Value("${mock.slow-millis:5000}") long slowMillis) {
        this.defaultScenario = defaultScenario;
        this.slowMillis = slowMillis;
    }

    @GetMapping("/stats")
    public ResponseEntity<String> stats() {
        return ResponseEntity.ok("{\"requests\":" + requests.get() + ",\"scenarios\":" + SCENARIOS.size() + "}");
    }

    @PostMapping(path = {"/{operation}", "/{operation}/{scenario}"}, consumes = MediaType.ALL_VALUE)
    public ResponseEntity<String> soap(@PathVariable String operation,
                                       @PathVariable(required = false) String scenario,
                                       @RequestBody(required = false) String body,
                                       @org.springframework.web.bind.annotation.RequestHeader(
                                               value = "Idempotency-Key", required = false) String idempotencyKey,
                                       HttpServletResponse response) throws InterruptedException {
        long sequence = requests.incrementAndGet();
        String chosen = (scenario == null || scenario.isBlank() ? defaultScenario : scenario)
                .toLowerCase(Locale.ROOT);
        // Only the operation and scenario are logged: request bodies can carry
        // subscriber data even in the mock, and are never stored.
        log.info("mock soap request #{} operation={} scenario={}", sequence, operation, chosen);

        String priorOutcome = idempotencyKey == null ? null : acceptedKeys.get(idempotencyKey);
        if (priorOutcome != null) {
            return priorOutcome.equals("business-error")
                    ? xml(200, envelope(operation, "<ReturnCode>1</ReturnCode><Duplicate>true</Duplicate>"))
                    : xml(200, envelope(operation, "<ReturnCode>0</ReturnCode><Duplicate>true</Duplicate>"));
        }
        // Only acceptance outcomes are cached. Connection/HTTP errors do not
        // prove acceptance; a business rejection remains the same rejection.
        if (idempotencyKey != null && !idempotencyKey.isBlank()) {
            if (List.of("success", "read-timeout", "response-lost", "duplicate").contains(chosen)) {
                acceptedKeys.putIfAbsent(idempotencyKey, "success");
            } else if ("business-error".equals(chosen)) {
                acceptedKeys.putIfAbsent(idempotencyKey, "business-error");
            }
        }

        return switch (chosen) {
            case "fault" -> xml(500, fault(operation));
            case "business-error" -> xml(200, envelope(operation, "<ReturnCode>1</ReturnCode>"
                    + "<ReturnMessage>synthetic rejection</ReturnMessage>"));
            case "http-500" -> ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .contentType(MediaType.TEXT_PLAIN).body("synthetic upstream failure");
            case "http-503" -> ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .contentType(MediaType.TEXT_PLAIN).body("synthetic unavailable");
            // The mock marks this as a simulated transport outcome. It does not
            // claim to reproduce a real TCP connection timeout.
            case "connect-timeout" -> ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                    .header("X-WOM-Mock-Outcome", "CONNECT_TIMEOUT").build();
            case "read-timeout" -> delayed(operation, sequence);
            case "response-lost" -> lost(operation, sequence, response);
            case "malformed" -> ResponseEntity.ok().contentType(MediaType.TEXT_XML)
                    .body("<soap:Envelope><soap:Body>");
            case "unexpected" -> xml(200, envelope(operation, "<Accepted>true</Accepted>"));
            case "duplicate" -> xml(200, envelope(operation, "<ReturnCode>0</ReturnCode>"
                    + "<Duplicate>true</Duplicate>"));
            case "success" -> xml(200, envelope(operation, "<ReturnCode>0</ReturnCode>"));
            default -> xml(400, envelope(operation, "<ReturnCode>99</ReturnCode>"
                    + "<ReturnMessage>unknown synthetic scenario</ReturnMessage>"));
        };
    }

    private ResponseEntity<String> delayed(String operation, long sequence) throws InterruptedException {
        Thread.sleep(slowMillis);
        return xml(200, envelope(operation, "<ReturnCode>0</ReturnCode>"
                + "<Accepted>true</Accepted><Sequence>" + sequence + "</Sequence>"));
    }

    /**
     * Simulates a response lost after the remote accepted the request: the server
     * marks acceptance, then answers with a status the client cannot use.
     */
    private ResponseEntity<String> lost(String operation, long sequence, HttpServletResponse response)
            throws InterruptedException {
        response.setHeader("X-Mock-Accepted", "true");
        Thread.sleep(slowMillis);
        return xml(200, envelope(operation, "<ReturnCode>0</ReturnCode>"
                + "<Accepted>true</Accepted><Sequence>" + sequence + "</Sequence>"));
    }

    private static ResponseEntity<String> xml(int status, String body) {
        return ResponseEntity.status(status).contentType(MediaType.TEXT_XML).body(body);
    }

    private static String envelope(String operation, String payload) {
        String safeOperation = operation.replaceAll("[^A-Za-z0-9_.-]", "_");
        return "<?xml version=\"1.0\" encoding=\"UTF-8\"?>"
                + "<soapenv:Envelope xmlns:soapenv=\"http://schemas.xmlsoap.org/soap/envelope/\""
                + " xmlns:bcs=\"urn:wom:poc:mock\">"
                + "<soapenv:Header/><soapenv:Body>"
                + "<bcs:" + safeOperation + "Response>" + payload + "</bcs:" + safeOperation + "Response>"
                + "</soapenv:Body></soapenv:Envelope>";
    }

    private static String fault(String operation) {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\"?>"
                + "<soapenv:Envelope xmlns:soapenv=\"http://schemas.xmlsoap.org/soap/envelope/\">"
                + "<soapenv:Body><soapenv:Fault>"
                + "<faultcode>soapenv:Server</faultcode>"
                + "<faultstring>synthetic fault for " + operation.replaceAll("[^A-Za-z0-9_.-]", "_")
                + "</faultstring></soapenv:Fault></soapenv:Body></soapenv:Envelope>";
    }
}
