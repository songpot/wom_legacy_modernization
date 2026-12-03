package com.cat.wom.shared.auth;

import com.cat.wom.iam.application.AuthService;
import com.cat.wom.shared.error.ForbiddenException;
import com.cat.wom.shared.error.UnauthorizedException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Optional;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * Authenticates /api routes except login, then enforces @RequireRole. Authorization is always
 * decided server-side; client-supplied roles are never trusted.
 */
@Component
public class AuthInterceptor implements HandlerInterceptor {

    public static final String USER_ATTRIBUTE = "wom.authenticatedUser";
    private static final String BEARER_PREFIX = "Bearer ";

    private final AuthService authService;

    public AuthInterceptor(AuthService authService) {
        this.authService = authService;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if (!(handler instanceof HandlerMethod handlerMethod)) {
            return true;
        }

        String authorization = request.getHeader("Authorization");
        if (authorization == null || !authorization.startsWith(BEARER_PREFIX)) {
            throw new UnauthorizedException("Authentication is required");
        }
        String token = authorization.substring(BEARER_PREFIX.length()).trim();
        if (token.isEmpty()) {
            throw new UnauthorizedException("Authentication is required");
        }

        Optional<AuthenticatedUser> user = authService.authenticate(token);
        if (user.isEmpty()) {
            throw new UnauthorizedException("Session is invalid or has expired");
        }

        AuthenticatedUser authenticated = user.get();
        RequireRole required = resolveRequirement(handlerMethod);
        if (required != null && authenticated.role() != required.value()) {
            throw new ForbiddenException("Role " + required.value() + " is required for this operation");
        }

        request.setAttribute(USER_ATTRIBUTE, authenticated);
        return true;
    }

    private static RequireRole resolveRequirement(HandlerMethod handlerMethod) {
        RequireRole onMethod = handlerMethod.getMethodAnnotation(RequireRole.class);
        return onMethod != null ? onMethod : handlerMethod.getBeanType().getAnnotation(RequireRole.class);
    }
}
