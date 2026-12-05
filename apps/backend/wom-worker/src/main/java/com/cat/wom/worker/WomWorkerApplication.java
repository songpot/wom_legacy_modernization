package com.cat.wom.worker;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Worker deployment boundary. It shares the same Domain/Application modules as the
 * API but contains no business logic and no HTTP surface (ADR-002). The scheduled
 * job below is a placeholder: no queue, integration call or state change is approved
 * for this phase.
 */
@SpringBootApplication(scanBasePackages = "com.cat.wom")
@EntityScan(basePackages = "com.cat.wom.infrastructure.persistence.entity")
@EnableJpaRepositories(basePackages = "com.cat.wom.infrastructure.persistence.repo")
@EnableScheduling
public class WomWorkerApplication {

    public static void main(String[] args) {
        SpringApplication.run(WomWorkerApplication.class, args);
    }

    @Configuration
    static class WorkerConfiguration {
    }
}
