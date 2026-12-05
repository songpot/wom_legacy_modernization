package com.cat.wom.api.security;

import com.cat.wom.application.port.ActorProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

@Component
public class SecurityActorProvider implements ActorProvider {

    private final String loginClaim;

    public SecurityActorProvider(@Value("${app.security.login-claim:preferred_username}") String loginClaim) {
        this.loginClaim = loginClaim;
    }

    @Override
    public Actor currentActor() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()) {
            return Actor.anonymous();
        }
        if (authentication instanceof JwtAuthenticationToken jwtAuthentication) {
            Jwt jwt = jwtAuthentication.getToken();
            String login = jwt.getClaimAsString(loginClaim);
            if (login == null || login.isBlank()) {
                login = jwt.getSubject();
            }
            return new Actor(jwt.getSubject(), login);
        }
        return new Actor(authentication.getName(), authentication.getName());
    }
}
