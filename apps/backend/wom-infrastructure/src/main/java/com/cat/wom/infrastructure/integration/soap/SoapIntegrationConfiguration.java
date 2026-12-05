package com.cat.wom.infrastructure.integration.soap;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.net.http.HttpClient;

/**
 * Chooses the SOAP client. With {@code app.integration.soap.enabled=false} (the
 * default) the refusing client is registered and no HTTP client exists at all.
 */
@Configuration
@EnableConfigurationProperties(SoapIntegrationProperties.class)
public class SoapIntegrationConfiguration {

    @Bean
    @ConditionalOnProperty(name = "app.integration.soap.enabled", havingValue = "false", matchIfMissing = true)
    public RefusingSoapOperationClient refusingSoapOperationClient() {
        return new RefusingSoapOperationClient();
    }

    @Bean
    @ConditionalOnProperty(name = "app.integration.soap.enabled", havingValue = "true")
    public HttpClient soapHttpClient(SoapIntegrationProperties properties) {
        return HttpClient.newBuilder()
                .connectTimeout(properties.getConnectTimeout())
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();
    }

    @Bean
    @ConditionalOnProperty(name = "app.integration.soap.enabled", havingValue = "true")
    public SoapHttpTransport soapHttpTransport(HttpClient soapHttpClient, SoapEnvelopeWriter writer,
                                               SoapResponseParser parser, SoapIntegrationProperties properties) {
        return new SoapHttpTransport(soapHttpClient, writer, parser, properties);
    }
}
