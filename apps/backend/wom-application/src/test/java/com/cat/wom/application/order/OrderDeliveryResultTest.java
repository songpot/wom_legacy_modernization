package com.cat.wom.application.order;

import com.cat.wom.application.integration.SoapCallResult;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class OrderDeliveryResultTest {

    @Test
    void retriesOnlyTransientHttpStatuses() {
        assertThat(OrderDeliveryResult.classify(new SoapCallResult(SoapCallResult.Outcome.HTTP_ERROR,
                503, null, null, null))).isEqualTo(OrderDeliveryResult.Kind.RETRY);
        assertThat(OrderDeliveryResult.classify(new SoapCallResult(SoapCallResult.Outcome.HTTP_ERROR,
                429, null, null, null))).isEqualTo(OrderDeliveryResult.Kind.RETRY);
        assertThat(OrderDeliveryResult.classify(new SoapCallResult(SoapCallResult.Outcome.HTTP_ERROR,
                400, null, null, null))).isEqualTo(OrderDeliveryResult.Kind.MANUAL_REVIEW);
    }
}
