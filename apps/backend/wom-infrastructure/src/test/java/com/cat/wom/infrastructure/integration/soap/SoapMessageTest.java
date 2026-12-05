package com.cat.wom.infrastructure.integration.soap;

import com.cat.wom.application.integration.SoapCallRequest;
import com.cat.wom.application.integration.SoapCallResult;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SoapMessageTest {

    private static final String BCS = "http://www.huawei.com/bme/cbsinterface/bcservices";
    private static final String CBS = "http://www.huawei.com/bme/cbsinterface/cbscommon";
    private static final SoapEnvelopeStyle STYLE = new SoapEnvelopeStyle(
            "http://schemas.xmlsoap.org/soap/envelope/", "soapenv", BCS, "bcs");

    private final SoapEnvelopeWriter writer = new SoapEnvelopeWriter();
    private final SoapResponseParser parser = new SoapResponseParser();

    private static SoapCallRequest request(String value) {
        return new SoapCallRequest("BcServicesSubActivationPort", "SubActivation", "corr-1",
                List.of(new SoapCallRequest.Field(CBS, "BusinessCode", value),
                        new SoapCallRequest.Field(BCS, "PrimaryIdentity", "SYNTHETIC-0001")));
    }

    @Test
    void writesTheEnvelopeWithExplicitNamespacesAndPrefixes() {
        String xml = writer.write(request("SUB"), STYLE);

        assertThat(xml).startsWith("<?xml version=\"1.0\" encoding=\"UTF-8\"?>");
        assertThat(xml).contains("xmlns:soapenv=\"http://schemas.xmlsoap.org/soap/envelope/\"");
        assertThat(xml).contains("xmlns:bcs=\"" + BCS + "\"");
        assertThat(xml).contains("xmlns:ns1=\"" + CBS + "\"");
        assertThat(xml).contains("<soapenv:Body>");
        assertThat(xml).contains("<bcs:SubActivation>");
        assertThat(xml).contains("<ns1:BusinessCode>SUB</ns1:BusinessCode>");
        assertThat(xml).contains("<bcs:PrimaryIdentity>SYNTHETIC-0001</bcs:PrimaryIdentity>");
        assertThat(xml).endsWith("</soapenv:Envelope>");
    }

    @Test
    void escapesValuesInsteadOfInjectingMarkup() {
        String xml = writer.write(request("<script>&\""), STYLE);

        assertThat(xml).contains("&lt;script&gt;&amp;\"");
        assertThat(xml).doesNotContain("<script>");
    }

    @Test
    void rejectsAnInvalidOperationName() {
        SoapCallRequest invalid = new SoapCallRequest("Port", "Sub<Activation>", null, List.of());

        org.assertj.core.api.Assertions.assertThatThrownBy(() -> writer.write(invalid, STYLE))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void parsesASuccessfulReturnCode() {
        String response = """
                <soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/">
                  <soapenv:Body>
                    <bcs:SubActivationExtResultMsg xmlns:bcs="%s">
                      <bcs:ResultHeader><cbs:ReturnCode xmlns:cbs="%s">0</cbs:ReturnCode></bcs:ResultHeader>
                    </bcs:SubActivationExtResultMsg>
                  </soapenv:Body>
                </soapenv:Envelope>
                """.formatted(BCS, CBS);

        ParsedSoapResponse parsed = parser.parse(response);
        assertThat(parsed.kind()).isEqualTo(ParsedSoapResponse.Kind.SUCCESS);
        assertThat(parsed.resultElement()).isEqualTo("SubActivationExtResultMsg");

        SoapCallResult result = parser.toResult(response, 200);
        assertThat(result.outcome()).isEqualTo(SoapCallResult.Outcome.SUCCESS);
        assertThat(result.httpStatus()).isEqualTo(200);
    }

    @Test
    void treatsANonZeroResultCodeAsABusinessError() {
        String response = """
                <soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/">
                  <soap:Body>
                    <bcs:Response xmlns:bcs="%s">
                      <Result><ReturnCode>ERR3001</ReturnCode><ReturnMessage>Subscriber not defined</ReturnMessage></Result>
                    </bcs:Response>
                  </soap:Body>
                </soap:Envelope>
                """.formatted(BCS);

        assertThat(parser.parse(response).kind()).isEqualTo(ParsedSoapResponse.Kind.BUSINESS_ERROR);
        assertThat(parser.toResult(response, 200).outcome())
                .isEqualTo(SoapCallResult.Outcome.BUSINESS_ERROR);
    }

    @Test
    void parsesASoap11FaultEvenWithHttp200() {
        String response = """
                <soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/">
                  <soapenv:Body>
                    <soapenv:Fault>
                      <faultcode>soapenv:Server</faultcode>
                      <faultstring>Internal error</faultstring>
                    </soapenv:Fault>
                  </soapenv:Body>
                </soapenv:Envelope>
                """;

        assertThat(parser.parse(response).kind()).isEqualTo(ParsedSoapResponse.Kind.SOAP_FAULT);
        SoapCallResult result = parser.toResult(response, 200);
        assertThat(result.outcome()).isEqualTo(SoapCallResult.Outcome.SOAP_FAULT);
        assertThat(result.faultCode()).isEqualTo("soapenv:Server");
        assertThat(result.faultMessage()).contains("Internal error");
    }

    @Test
    void parsesASoap12Fault() {
        String response = """
                <env:Envelope xmlns:env="http://www.w3.org/2003/05/soap-envelope">
                  <env:Body>
                    <env:Fault>
                      <env:Code><env:Value>env:Receiver</env:Value></env:Code>
                      <env:Reason><env:Text xml:lang="en">Downstream unavailable</env:Text></env:Reason>
                    </env:Fault>
                  </env:Body>
                </env:Envelope>
                """;

        ParsedSoapResponse parsed = parser.parse(response);
        assertThat(parsed.kind()).isEqualTo(ParsedSoapResponse.Kind.SOAP_FAULT);
        assertThat(parsed.faultCode()).isEqualTo("env:Receiver");
        assertThat(parsed.faultMessage()).contains("Downstream unavailable");
    }

    @Test
    void rejectsMalformedXmlAndDoctypeDeclarations() {
        assertThat(parser.parse("<soapenv:Envelope>").kind())
                .isEqualTo(ParsedSoapResponse.Kind.MALFORMED);
        assertThat(parser.parse("not xml at all").kind())
                .isEqualTo(ParsedSoapResponse.Kind.MALFORMED);

        String xxe = """
                <?xml version="1.0"?>
                <!DOCTYPE foo [<!ENTITY xxe SYSTEM "file:///etc/passwd">]>
                <soap:Envelope xmlns:soap="http://schemas.xmlsoap.org/soap/envelope/">
                  <soap:Body><x>&xxe;</x></soap:Body>
                </soap:Envelope>
                """;
        assertThat(parser.parse(xxe).kind()).isEqualTo(ParsedSoapResponse.Kind.MALFORMED);
    }

    @Test
    void doesNotTreatAnUnverifiedShapeAsSuccess() {
        String response = """
                <soapenv:Envelope xmlns:soapenv="http://schemas.xmlsoap.org/soap/envelope/">
                  <soapenv:Body>
                    <bcs:UnknownResponse xmlns:bcs="%s"><bcs:Value>ok</bcs:Value></bcs:UnknownResponse>
                  </soapenv:Body>
                </soapenv:Envelope>
                """.formatted(BCS);

        assertThat(parser.parse(response).kind())
                .isEqualTo(ParsedSoapResponse.Kind.UNEXPECTED_STRUCTURE);
        assertThat(parser.toResult(response, 200).outcome())
                .isEqualTo(SoapCallResult.Outcome.CONTRACT_NOT_VERIFIED);
    }
}
