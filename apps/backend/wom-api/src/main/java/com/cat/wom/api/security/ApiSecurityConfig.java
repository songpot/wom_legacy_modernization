package com.cat.wom.api.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Stateless API security (deny by default).
 *
 * <p>The browser session, CSRF token and token refresh belong to the Next.js BFF
 * (OIDC + BFF decision); this service only accepts a bearer JWT from the BFF or a
 * service account. Because the API sets no cookies, CSRF protection is not
 * applicable here and is disabled explicitly — see security-design.md §4.
 *
 * <p>OIDC is provider-neutral: the issuer comes from
 * {@code WOM_OIDC_ISSUER_URI}, bound to Spring's resource-server issuer property. When it is absent
 * (local POC without an IdP) no bearer decoder is registered, so every request is
 * rejected unless a test supplies an authenticated context.
 */
@Configuration
public class ApiSecurityConfig {

    @Bean
    SecurityFilterChain apiFilterChain(HttpSecurity http,
            @Value("${spring.security.oauth2.resourceserver.jwt.issuer-uri:}") String issuerUri,
            org.springframework.beans.factory.ObjectProvider<DevApiKeyFilter> devApiKeyFilter)
            throws Exception {
        http
                .csrf(csrf -> csrf.disable())
                .cors(Customizer.withDefaults())
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .formLogin(form -> form.disable())
                .httpBasic(basic -> basic.disable())
                .exceptionHandling(handling -> handling.authenticationEntryPoint(
                        new org.springframework.security.web.authentication.HttpStatusEntryPoint(
                                org.springframework.http.HttpStatus.UNAUTHORIZED)))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/actuator/health", "/actuator/health/**", "/actuator/info").permitAll()
                        .anyRequest().authenticated());
        if (issuerUri != null && !issuerUri.isBlank()) {
            http.oauth2ResourceServer(resource -> resource.jwt(Customizer.withDefaults()));
        }
        // Only present with the "local" profile: development API-key authentication.
        DevApiKeyFilter devFilter = devApiKeyFilter.getIfAvailable();
        if (devFilter != null) {
            http.addFilterBefore(devFilter,
                    org.springframework.security.web.authentication.AnonymousAuthenticationFilter.class);
        }
        return http.build();
    }
}
