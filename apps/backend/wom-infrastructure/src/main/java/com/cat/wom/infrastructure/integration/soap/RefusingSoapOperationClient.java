package com.cat.wom.infrastructure.integration.soap;

import com.cat.wom.application.integration.SoapCallRequest;
import com.cat.wom.application.integration.SoapCallResult;
import com.cat.wom.application.integration.SoapOperationClient;

/**
 * The shipped client while the legacy SOAP contract is unverified.
 *
 * <p>It cannot be pointed at a host, so no outbound call is possible from the
 * application in this phase. Callers receive a typed outcome instead of an
 * exception, which lets them record a clearly-labelled non-result rather than
 * pretending the external operation happened.
 */
public class RefusingSoapOperationClient implements SoapOperationClient {

    @Override
    public SoapCallResult call(SoapCallRequest request) {
        return SoapCallResult.contractNotVerified(
                "legacy SOAP contract is not verified (API-DOC-CLR-03/08/09/20)");
    }
}
