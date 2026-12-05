package com.cat.wom.api.security;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DevApiKeyFilterTest {

    @Test
    void refusesToStartWhenNoDeveloperKeyWasConfigured() {
        assertThatThrownBy(() -> new DevApiKeyFilter(" ", "admin"))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("WOM_DEV_API_KEY must be set");
    }
}
