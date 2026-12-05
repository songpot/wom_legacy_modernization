package com.cat.wom.infrastructure.integration.soap;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * SOAP integration configuration.
 *
 * <p>{@code mode=OFF} (the default) registers a client that cannot call anything.
 * {@code mode=MOCK} is the only enabled target in the POC: an explicitly
 * configured local mock server. {@code mode=REAL} also requires
 * {@code enabled=true} and an explicit host allowlist, because the legacy
 * contract, auth and error catalog are still unverified.
 */
@ConfigurationProperties("app.integration.soap")
public class SoapIntegrationProperties {

    public enum Mode {
        OFF,
        MOCK,
        REAL
    }

    /** Real outbound calls stay off until the contract and auth are approved. */
    private boolean enabled = false;

    private Mode mode = Mode.OFF;

    /** Protocol + host + first path segment, e.g. http://mock-soap:8090/mock-soap. */
    private String baseUrl = "";

    /**
     * Destinations a call may reach. The default only covers the compose mock
     * service and loopback, so an arbitrary external host cannot be configured by
     * accident (SSRF guard).
     */
    private List<String> allowedHosts = new ArrayList<>(List.of("mock-soap", "localhost", "127.0.0.1", "::1"));

    private Duration connectTimeout = Duration.ofSeconds(3);
    private Duration readTimeout = Duration.ofSeconds(10);

    /** Response bodies larger than this are rejected before parsing. */
    private int maxResponseBytes = 64 * 1024;

    private String envelopeNamespace = "http://schemas.xmlsoap.org/soap/envelope/";
    private String envelopePrefix = "soapenv";
    private String operationNamespace = "http://www.huawei.com/bme/cbsinterface/bcservices";
    private String operationPrefix = "bcs";

    /** Optional scenario the mock server should return; empty means its default. */
    private String mockScenario = "";

    public SoapEnvelopeStyle style() {
        return new SoapEnvelopeStyle(envelopeNamespace, envelopePrefix, operationNamespace, operationPrefix);
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public Mode getMode() {
        return mode;
    }

    public void setMode(Mode mode) {
        this.mode = mode;
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
    }

    public List<String> getAllowedHosts() {
        return allowedHosts;
    }

    public void setAllowedHosts(List<String> allowedHosts) {
        this.allowedHosts = allowedHosts;
    }

    public Duration getConnectTimeout() {
        return connectTimeout;
    }

    public void setConnectTimeout(Duration connectTimeout) {
        this.connectTimeout = connectTimeout;
    }

    public Duration getReadTimeout() {
        return readTimeout;
    }

    public void setReadTimeout(Duration readTimeout) {
        this.readTimeout = readTimeout;
    }

    public int getMaxResponseBytes() {
        return maxResponseBytes;
    }

    public void setMaxResponseBytes(int maxResponseBytes) {
        this.maxResponseBytes = maxResponseBytes;
    }

    public String getEnvelopeNamespace() {
        return envelopeNamespace;
    }

    public void setEnvelopeNamespace(String envelopeNamespace) {
        this.envelopeNamespace = envelopeNamespace;
    }

    public String getEnvelopePrefix() {
        return envelopePrefix;
    }

    public void setEnvelopePrefix(String envelopePrefix) {
        this.envelopePrefix = envelopePrefix;
    }

    public String getOperationNamespace() {
        return operationNamespace;
    }

    public void setOperationNamespace(String operationNamespace) {
        this.operationNamespace = operationNamespace;
    }

    public String getOperationPrefix() {
        return operationPrefix;
    }

    public void setOperationPrefix(String operationPrefix) {
        this.operationPrefix = operationPrefix;
    }

    public String getMockScenario() {
        return mockScenario;
    }

    public void setMockScenario(String mockScenario) {
        this.mockScenario = mockScenario;
    }
}
