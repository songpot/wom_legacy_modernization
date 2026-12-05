package com.cat.wom.infrastructure.integration.soap;

import java.net.URI;
import java.util.List;
import java.util.Locale;

/**
 * SSRF guard for the SOAP destination.
 *
 * <p>The base URL is configuration, but a bad value must not turn the worker into
 * a generic HTTP client for the internal network. Only {@code http}/{@code https}
 * without user-info is accepted, redirects are disabled by the HttpClient, and the
 * resolved host must be one of the configured {@code allowed-hosts}.
 */
final class SoapEndpointGuard {

    private final String baseUrl;
    private final List<String> allowedHosts;

    SoapEndpointGuard(String baseUrl, List<String> allowedHosts) {
        this.baseUrl = baseUrl;
        this.allowedHosts = allowedHosts == null ? List.of() : allowedHosts.stream()
                .filter(host -> host != null && !host.isBlank())
                .map(host -> host.trim().toLowerCase(Locale.ROOT))
                .toList();
    }

    URI resolve(String endpointPort) {
        if (baseUrl == null || baseUrl.isBlank()) {
            throw new SoapEndpointException("app.integration.soap.base-url is required");
        }
        if (endpointPort == null || endpointPort.isBlank()) {
            throw new SoapEndpointException("the SOAP operation path is required");
        }
        URI base;
        try {
            base = URI.create(baseUrl.trim());
        } catch (IllegalArgumentException invalid) {
            throw new SoapEndpointException("the SOAP base URL is not a valid URI");
        }
        if (base.getScheme() == null || !(base.getScheme().equals("http") || base.getScheme().equals("https"))) {
            throw new SoapEndpointException("only http/https SOAP endpoints are allowed");
        }
        if (base.getUserInfo() != null) {
            throw new SoapEndpointException("credentials must not be embedded in the SOAP URL");
        }
        String host = base.getHost();
        if (host == null || host.isBlank()) {
            throw new SoapEndpointException("the SOAP base URL has no host");
        }
        if (!allowedHosts.contains(host.toLowerCase(Locale.ROOT))) {
            throw new SoapEndpointException("the SOAP host is not in app.integration.soap.allowed-hosts");
        }
        // The operation is a path segment, never a full URL: no "//host" escape.
        if (endpointPort.startsWith("//") || endpointPort.contains("://") || endpointPort.contains("..")) {
            throw new SoapEndpointException("the SOAP operation path is invalid");
        }
        String path = endpointPort.replace("?wsdl", "").replaceAll("^/+", "");
        return URI.create(base.toString().replaceAll("/+$", "") + "/" + path);
    }

    static final class SoapEndpointException extends RuntimeException {
        SoapEndpointException(String message) {
            super(message);
        }
    }
}
