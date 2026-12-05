package com.cat.wom.domain.security;

import java.time.LocalDateTime;

public record AppUser(
        long userId,
        Long operatorId,
        String userName,
        String loginName,
        Long profileId,
        String profileName,
        String phoneWork,
        String phoneMobile,
        String email,
        UserStatus status,
        LocalDateTime lastModified,
        int version) {

    public AppUser {
        require("userName", userName, 120);
        require("loginName", loginName, 60);
        if (loginName.contains(" ")) {
            throw new IllegalArgumentException("loginName must not contain spaces");
        }
        if (email != null && !email.isBlank() && !email.contains("@")) {
            throw new IllegalArgumentException("email is not valid");
        }
    }

    private static void require(String field, String value, int maxLength) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(field + " is required");
        }
        if (value.trim().length() > maxLength) {
            throw new IllegalArgumentException(field + " must be at most " + maxLength + " characters");
        }
    }
}
