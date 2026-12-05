package com.cat.wom.infrastructure.integration.soap;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * SOAP integration configuration. Nothing here is a verified legacy contract
 * value: the defaults only describe WHAT must be supplied before a real call is
 * permitted ({@code enabled=false} keeps every call disabled).
 */
@ConfigurationProperties("app.integration.soap")
public class SoapIntegrationProperties {

    /** Real outbound calls stay off until the contract and auth are approved. */
    private boolean enabled = false;

    /** Protocol + host + first path segment, e.g. http://host:8000/cat_wom/services. */
    private String baseUrl = "";

    private Duration connectTimeout = Duration.ofSeconds(3);
    private Duration readTimeout = Duration.ofSeconds(10);

    private String envelopeNamespace = "http://schemas.xmlsoap.org/soap/envelope/";
    private String envelopePrefix = "soapenv";
    private String operationNamespace = "http://www.huawei.com/bme/cbsinterface/bcservices";
    private String operationPrefix = "bcs";

    public SoapEnvelopeStyle style() {
        return new SoapEnvelopeStyle(envelopeNamespace, envelopePrefix, operationNamespace, operationPrefix);
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getBaseUrl() {
        return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
        this.baseUrl = baseUrl;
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
}
