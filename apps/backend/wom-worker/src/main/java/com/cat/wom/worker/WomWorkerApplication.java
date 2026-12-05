package com.cat.wom.worker;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

/**
 * Worker deployment boundary. It shares the same Domain/Application modules as
 * the API and processes the transactional outbox without owning persistence entities.
 */
@SpringBootApplication(scanBasePackages = "com.cat.wom")
@EntityScan(basePackages = "com.cat.wom.infrastructure.persistence.entity")
@EnableJpaRepositories(basePackages = "com.cat.wom.infrastructure.persistence.repo")
public class WomWorkerApplication {

    public static void main(String[] args) {
        SpringApplication.run(WomWorkerApplication.class, args);
    }
}
