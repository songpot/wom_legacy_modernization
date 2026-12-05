package com.cat.wom.infrastructure.integration.soap;

import com.cat.wom.application.integration.SoapOperationClient;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SoapIntegrationConfigurationTest {

    private final SoapIntegrationConfiguration configuration = new SoapIntegrationConfiguration();

    @Test
    void realModeIsAlwaysRefusedEvenWhenEnabled() {
        SoapIntegrationProperties properties = new SoapIntegrationProperties();
        properties.setMode(SoapIntegrationProperties.Mode.REAL);
        properties.setEnabled(true);
        properties.setBaseUrl("https://example.invalid/soap");
        properties.setAllowedHosts(java.util.List.of("example.invalid"));

        SoapOperationClient client = configuration.soapOperationClient(properties,
                new SoapEnvelopeWriter(), new SoapResponseParser(), new SimpleMeterRegistry());

        assertThat(client).isInstanceOf(RefusingSoapOperationClient.class);
    }

    @Test
    void mockModeRefusesAnExternalDestination() {
        SoapIntegrationProperties properties = new SoapIntegrationProperties();
        properties.setMode(SoapIntegrationProperties.Mode.MOCK);
        properties.setEnabled(true);
        properties.setBaseUrl("https://example.invalid/soap");
        properties.setAllowedHosts(java.util.List.of("example.invalid"));

        SoapOperationClient client = configuration.soapOperationClient(properties,
                new SoapEnvelopeWriter(), new SoapResponseParser(), new SimpleMeterRegistry());

        assertThat(client).isInstanceOf(RefusingSoapOperationClient.class);
    }
}
