package com.cat.wom.iam.domain;

import java.time.LocalDateTime;

public record UserSession(String tokenHash, long userId, LocalDateTime issuedAt, LocalDateTime expiresAt,
        LocalDateTime revokedAt) {
}
