package com.cat.wom.infrastructure.integration.soap;

import com.cat.wom.application.integration.SoapCallResult;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;

/** Reads the approved synthetic fixtures from the test classpath. */
class SoapFixturesTest {

    private final SoapResponseParser parser = new SoapResponseParser();

    private static String fixture(String name) throws IOException {
        try (InputStream stream = SoapFixturesTest.class.getResourceAsStream("/soap/" + name)) {
            assertThat(stream).as("fixture %s must exist", name).isNotNull();
            return new String(stream.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    void successFixtureParsesAsSuccess() throws IOException {
        String xml = fixture("sub-activation-success.xml");
        assertThat(parser.parse(xml).kind()).isEqualTo(ParsedSoapResponse.Kind.SUCCESS);
        assertThat(parser.toResult(xml, 200).outcome()).isEqualTo(SoapCallResult.Outcome.SUCCESS);
    }

    @Test
    void businessErrorFixtureIsNotSuccess() throws IOException {
        String xml = fixture("sub-activation-business-error.xml");
        assertThat(parser.parse(xml).kind()).isEqualTo(ParsedSoapResponse.Kind.BUSINESS_ERROR);
        assertThat(parser.toResult(xml, 200).outcome()).isEqualTo(SoapCallResult.Outcome.BUSINESS_ERROR);
    }

    @Test
    void faultFixtureParsesAsSoapFault() throws IOException {
        String xml = fixture("sub-activation-fault.xml");
        ParsedSoapResponse parsed = parser.parse(xml);
        assertThat(parsed.kind()).isEqualTo(ParsedSoapResponse.Kind.SOAP_FAULT);
        assertThat(parsed.faultMessage()).contains("Synthetic downstream failure");
    }

    @Test
    void fixturesContainNoRealSubscriberIdentifiers() throws IOException {
        for (String name : new String[] {"sub-activation-success.xml", "sub-activation-business-error.xml",
                "sub-activation-fault.xml"}) {
            String xml = fixture(name);
            assertThat(xml).contains("SYNTHETIC");
            assertThat(xml).doesNotContain("8300000", "6683013", "AccessSecurity", "Password");
        }
    }
}
