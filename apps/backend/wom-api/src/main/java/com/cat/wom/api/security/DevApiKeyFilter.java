package com.cat.wom.api.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Profile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

/**
 * DEVELOPMENT ONLY authentication for the local POC stack.
 *
 * <p>Active only with the {@code local} profile. When {@code app.security.dev-api-key}
 * is set, a request carrying the same value in {@code X-WOM-Dev-Key} is treated as the
 * configured actor ({@code app.security.dev-actor}). This exists because the approved
 * POC has no identity provider yet: the browser never sees this key, only the Next.js
 * BFF proxy adds it server-side. Real deployments use OIDC (see ApiSecurityConfig).
 */
@Component
@Profile("local & !prod & !production")
public class DevApiKeyFilter extends OncePerRequestFilter {

    public static final String HEADER = "X-WOM-Dev-Key";

    private final String apiKey;
    private final String actor;

    public DevApiKeyFilter(@Value("${app.security.dev-api-key:}") String apiKey,
                           @Value("${app.security.dev-actor:admin}") String actor) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException(
                    "WOM_DEV_API_KEY must be set for the local profile; refusing to start with "
                            + "development authentication silently disabled.");
        }
        this.apiKey = apiKey;
        this.actor = actor;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String provided = request.getHeader(HEADER);
        if (provided != null && provided.equals(apiKey)
                && SecurityContextHolder.getContext().getAuthentication() == null) {
            SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                    actor, null, List.of(new SimpleGrantedAuthority("ROLE_USER"))));
        }
        chain.doFilter(request, response);
    }
}
