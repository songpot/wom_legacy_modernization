package com.cat.wom.shared.auth;

public record AuthenticatedUser(long id, String username, String displayName, Role role) {
}
