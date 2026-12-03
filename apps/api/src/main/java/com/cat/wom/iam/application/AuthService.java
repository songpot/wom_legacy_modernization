package com.cat.wom.iam.application;

import com.cat.wom.config.AuthProperties;
import com.cat.wom.iam.domain.SessionRepository;
import com.cat.wom.iam.domain.UserAccount;
import com.cat.wom.iam.domain.UserAccountRepository;
import com.cat.wom.iam.domain.UserSession;
import com.cat.wom.shared.auth.AuthenticatedUser;
import com.cat.wom.shared.auth.TokenHasher;
import com.cat.wom.shared.error.UnauthorizedException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.Optional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/**
 * POC-only mock authentication: local users and opaque server-side sessions. Production uses
 * OIDC + BFF (ADR-007). Passwords are BCrypt-hashed and never stored in plaintext.
 */
@Service
public class AuthService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserAccountRepository users;
    private final SessionRepository sessions;
    private final PasswordEncoder passwordEncoder;
    private final AuthProperties properties;
    private final Clock clock;

    public AuthService(UserAccountRepository users, SessionRepository sessions, PasswordEncoder passwordEncoder,
            AuthProperties properties, Clock clock) {
        this.users = users;
        this.sessions = sessions;
        this.passwordEncoder = passwordEncoder;
        this.properties = properties;
        this.clock = clock;
    }

    public LoginResult login(String username, String password) {
        Optional<UserAccount> user = users.findByUsername(username).filter(UserAccount::enabled);
        if (user.isEmpty() || !passwordEncoder.matches(password, user.get().passwordHash())) {
            throw new UnauthorizedException("Invalid username or password");
        }

        String token = newToken();
        LocalDateTime issuedAt = LocalDateTime.now(clock);
        LocalDateTime expiresAt = issuedAt.plusMinutes(properties.sessionTtlMinutes());
        sessions.create(new UserSession(TokenHasher.sha256Hex(token), user.get().id(), issuedAt, expiresAt, null));
        return new LoginResult(token, expiresAt, toPrincipal(user.get()));
    }

    public Optional<AuthenticatedUser> authenticate(String token) {
        return sessions.findActive(TokenHasher.sha256Hex(token), LocalDateTime.now(clock))
                .flatMap(session -> users.findById(session.userId()))
                .filter(UserAccount::enabled)
                .map(AuthService::toPrincipal);
    }

    public void logout(String token) {
        sessions.revoke(TokenHasher.sha256Hex(token), LocalDateTime.now(clock));
    }

    private static String newToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static AuthenticatedUser toPrincipal(UserAccount user) {
        return new AuthenticatedUser(user.id(), user.username(), user.displayName(), user.role());
    }

    public record LoginResult(String token, LocalDateTime expiresAt, AuthenticatedUser user) {
    }
}
