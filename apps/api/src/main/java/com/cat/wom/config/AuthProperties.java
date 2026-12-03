package com.cat.wom.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "wom.auth")
public record AuthProperties(long sessionTtlMinutes) {
}
