package com.cat.wom.domain.security;

import java.time.LocalDateTime;
import java.util.List;

public record Profile(
        long profileId,
        String profileName,
        String description,
        LocalDateTime lastModified,
        int version,
        List<MenuPermission> permissions) {

    public Profile {
        if (profileName == null || profileName.trim().isEmpty()) {
            throw new IllegalArgumentException("profileName is required");
        }
        if (profileName.trim().length() > 120) {
            throw new IllegalArgumentException("profileName must be at most 120 characters");
        }
        profileName = profileName.trim();
        description = description == null ? null : description.trim();
        permissions = permissions == null ? List.of() : List.copyOf(permissions);
    }

    public boolean allows(long menuId, Permission permission) {
        return permissions.stream()
                .filter(row -> row.menuId() == menuId)
                .anyMatch(row -> row.granted().contains(permission));
    }

    public boolean allowsAny(Permission permission) {
        return permissions.stream().anyMatch(row -> row.granted().contains(permission));
    }
}
