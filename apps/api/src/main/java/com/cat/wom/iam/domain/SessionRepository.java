package com.cat.wom.iam.domain;

import java.time.LocalDateTime;
import java.util.Optional;

public interface SessionRepository {

    void create(UserSession session);

    Optional<UserSession> findActive(String tokenHash, LocalDateTime now);

    void revoke(String tokenHash, LocalDateTime at);
}
