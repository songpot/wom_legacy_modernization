package com.cat.wom.iam.domain;

import com.cat.wom.shared.auth.Role;

public record UserAccount(long id, String username, String displayName, Role role, String passwordHash,
        boolean enabled) {
}
