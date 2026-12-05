package com.cat.wom.api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication(scanBasePackages = "com.cat.wom")
@EntityScan(basePackages = "com.cat.wom.infrastructure.persistence.entity")
@EnableJpaRepositories(basePackages = "com.cat.wom.infrastructure.persistence.repo")
public class WomApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(WomApiApplication.class, args);
    }
}
