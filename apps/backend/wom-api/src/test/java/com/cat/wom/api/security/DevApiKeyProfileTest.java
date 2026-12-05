package com.cat.wom.api.security;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Profiles;
import org.springframework.core.annotation.AnnotatedElementUtils;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class DevApiKeyProfileTest {

    @Test
    void developmentKeyIsEnabledOnlyForLocalNonProductionProfiles() {
        Profile annotation = AnnotatedElementUtils.findMergedAnnotation(DevApiKeyFilter.class, Profile.class);
        assertThat(annotation).isNotNull();
        Profiles devProfile = Profiles.of(annotation.value());

        assertThat(matches(devProfile, "local")).isTrue();
        assertThat(matches(devProfile, "local", "prod")).isFalse();
        assertThat(matches(devProfile, "local", "production")).isFalse();
        assertThat(matches(devProfile, "prod")).isFalse();
    }

    private static boolean matches(Profiles expression, String... activeProfiles) {
        Set<String> active = Set.of(activeProfiles);
        return expression.matches(active::contains);
    }
}
