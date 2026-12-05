package com.cat.wom.domain.security;

import java.util.List;
import java.util.Set;

/** One row of the Profile role grid (legacy shows menu, level, permission). */
public record MenuPermission(long menuId, String menuName, int level, Set<Permission> granted) {

    public MenuPermission {
        granted = granted == null ? Set.of() : Set.copyOf(granted);
    }

    public static MenuPermission of(long menuId, String menuName, int level, List<String> permissions) {
        Set<Permission> parsed = permissions == null
                ? Set.of()
                : permissions.stream().map(value -> Permission.valueOf(value.trim().toUpperCase()))
                        .collect(java.util.stream.Collectors.toUnmodifiableSet());
        return new MenuPermission(menuId, menuName, level, parsed);
    }

    public String permissionText() {
        return java.util.Arrays.stream(Permission.values())
                .filter(granted::contains)
                .map(value -> value.name().charAt(0) + value.name().substring(1).toLowerCase())
                .collect(java.util.stream.Collectors.joining(" "));
    }
}
