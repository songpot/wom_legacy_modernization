package com.cat.wom.iam.infrastructure;

import com.cat.wom.iam.domain.SessionRepository;
import com.cat.wom.iam.domain.UserSession;
import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
public class JpaSessionRepository implements SessionRepository {

    private final JpaSessionJpaRepository jpa;
    private final JpaUserAccountJpaRepository users;

    public JpaSessionRepository(JpaSessionJpaRepository jpa, JpaUserAccountJpaRepository users) {
        this.jpa = jpa;
        this.users = users;
    }

    @Override
    @Transactional
    public void create(UserSession session) {
        UserAccountEntity user = users.findById(session.userId())
                .orElseThrow(() -> new IllegalStateException("Session user does not exist"));
        jpa.save(new SessionEntity(session.tokenHash(), user, session.issuedAt(), session.expiresAt()));
    }

    @Override
    public Optional<UserSession> findActive(String tokenHash, LocalDateTime now) {
        return jpa.findActive(tokenHash, now).map(entity -> new UserSession(entity.getTokenHash(),
                entity.getUser().getId(), entity.getIssuedAt(), entity.getExpiresAt(), entity.getRevokedAt()));
    }

    @Override
    @Transactional
    public void revoke(String tokenHash, LocalDateTime at) {
        jpa.findById(tokenHash).ifPresent(session -> {
            if (session.getRevokedAt() == null) {
                session.revoke(at);
            }
        });
    }
}
