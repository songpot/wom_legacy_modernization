package com.cat.wom.infrastructure.integration.soap;

import com.cat.wom.application.integration.SoapOperationClient;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import io.micrometer.core.instrument.MeterRegistry;

import java.net.http.HttpClient;
import java.net.URI;
import java.util.Locale;
import java.util.Set;

/**
 * Chooses the SOAP client from {@code app.integration.soap.mode}.
 *
 * <ul>
 *   <li>{@code off} (default): {@link RefusingSoapOperationClient}; no HTTP client exists.</li>
 *   <li>{@code mock}: transport to an explicitly configured local mock server only.</li>
 *   <li>{@code real}: always refused in this POC; real endpoints are out of scope.</li>
 * </ul>
 */
@Configuration
@EnableConfigurationProperties(SoapIntegrationProperties.class)
public class SoapIntegrationConfiguration {

    @Bean
    public SoapOperationClient soapOperationClient(SoapIntegrationProperties properties,
                                                   SoapEnvelopeWriter writer,
                                                   SoapResponseParser parser,
                                                   MeterRegistry meters) {
        SoapIntegrationProperties.Mode mode = properties.getMode() == null
                ? SoapIntegrationProperties.Mode.OFF : properties.getMode();
        if (mode == SoapIntegrationProperties.Mode.REAL) {
            return new RefusingSoapOperationClient();
        }
        if (mode != SoapIntegrationProperties.Mode.MOCK || !properties.isEnabled()
                || !isLocalMock(properties.getBaseUrl())) {
            return new RefusingSoapOperationClient();
        }
        HttpClient client = HttpClient.newBuilder()
                .connectTimeout(properties.getConnectTimeout())
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
        return new SoapHttpTransport(client, writer, parser, properties, meters);
    }

    private static boolean isLocalMock(String baseUrl) {
        try {
            URI uri = URI.create(baseUrl == null ? "" : baseUrl.trim());
            String host = uri.getHost();
            return host != null && Set.of("mock-soap", "localhost", "127.0.0.1", "[::1]")
                    .contains(host.toLowerCase(Locale.ROOT));
        } catch (IllegalArgumentException invalid) {
            return false;
        }
    }
}
