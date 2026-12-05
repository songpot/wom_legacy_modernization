package com.cat.wom.mocksoap;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class MockSoapControllerTest {

    private final MockMvc mvc = MockMvcBuilders
            .standaloneSetup(new MockSoapController("success", 20))
            .build();

    private org.springframework.test.web.servlet.ResultActions call(String scenario) throws Exception {
        return mvc.perform(post("/mock-soap/SubActivation/" + scenario)
                .contentType("text/xml")
                .content("<soapenv:Envelope/>"));
    }

    @Test
    void successReturnsAnExplicitResultCodeZero() throws Exception {
        call("success")
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("<ReturnCode>0</ReturnCode>")));
    }

    @Test
    void businessErrorReturnsANonZeroResultCodeOverHttp200() throws Exception {
        call("business-error")
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("<ReturnCode>1</ReturnCode>")));
    }

    @Test
    void faultReturnsASoapFault() throws Exception {
        call("fault")
                .andExpect(status().is5xxServerError())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("Fault")));
    }

    @Test
    void httpScenariosUseARealErrorStatus() throws Exception {
        call("http-500").andExpect(status().isInternalServerError());
        call("http-503").andExpect(status().isServiceUnavailable());
    }

    @Test
    void malformedReturnsBrokenXml() throws Exception {
        call("malformed")
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.startsWith("<soap:Envelope><soap:Body>")));
    }

    @Test
    void unexpectedOmitsTheResultCode() throws Exception {
        call("unexpected")
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("ReturnCode"))));
    }

    @Test
    void duplicateAndResponseLostAreLabelledSynthetic() throws Exception {
        call("duplicate")
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("<Duplicate>true</Duplicate>")));
        call("response-lost")
                .andExpect(header().string("X-Mock-Accepted", "true"));
    }

    @Test
    void repeatedIdempotencyKeyIsAcceptedOnlyOnce() throws Exception {
        mvc.perform(post("/mock-soap/SubActivation/success").header("Idempotency-Key", "order-1-step-1")
                        .contentType("text/xml").content("<soapenv:Envelope/>"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("<Duplicate>true</Duplicate>"))));

        mvc.perform(post("/mock-soap/SubActivation/success").header("Idempotency-Key", "order-1-step-1")
                        .contentType("text/xml").content("<soapenv:Envelope/>"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("<Duplicate>true</Duplicate>")));
    }

    @Test
    void connectionTimeoutScenarioIsClearlyMarkedAsSynthetic() throws Exception {
        call("connect-timeout")
                .andExpect(status().isServiceUnavailable())
                .andExpect(header().string("X-WOM-Mock-Outcome", "CONNECT_TIMEOUT"));
    }

    @Test
    void theDefaultScenarioIsUsedWithoutAPathSegment() throws Exception {
        mvc.perform(post("/mock-soap/SubActivation").contentType("text/xml").content("<x/>"))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("<ReturnCode>0</ReturnCode>")));
    }
}
