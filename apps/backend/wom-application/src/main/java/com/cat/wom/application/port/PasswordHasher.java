package com.cat.wom.application.port;

/** BCrypt-style hashing port; no plaintext password ever reaches persistence. */
public interface PasswordHasher {

    String hash(String rawPassword);
}
