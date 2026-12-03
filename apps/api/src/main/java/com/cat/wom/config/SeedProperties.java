package com.cat.wom.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "wom.seed")
public record SeedProperties(
        boolean enabled,
        String operatorPassword,
        String viewerPassword,
        String sampleCsv,
        int maxSampleRecords,
        int syntheticFallbackRecords
) {
}
