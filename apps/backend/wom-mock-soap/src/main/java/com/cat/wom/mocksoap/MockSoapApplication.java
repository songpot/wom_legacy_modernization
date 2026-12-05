package com.cat.wom.mocksoap;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Local mock SOAP server for the POC integration pipeline.
 *
 * <p>Every response is synthetic and invented for failure-handling tests. None of
 * the codes or elements here is a verified Huawei CBS/OCS contract value; see
 * documentation/14-reliable-order-processing/04-mock-soap-server.md.
 */
@SpringBootApplication
public class MockSoapApplication {

    public static void main(String[] args) {
        SpringApplication.run(MockSoapApplication.class, args);
    }
}
