package com.cat.wom.domain.security;

import java.time.LocalDateTime;

public record Menu(
        long menuId,
        String menuName,
        String description,
        String url,
        int level,
        Integer orderNo,
        String system,
        Long parentMenuId,
        boolean visible,
        LocalDateTime lastModified,
        int version) {

    public Menu {
        require("menuName", menuName, 120);
        require("url", url, 255);
        if (level < 1) {
            throw new IllegalArgumentException("level must be >= 1");
        }
        if (parentMenuId != null && parentMenuId == menuId) {
            throw new IllegalArgumentException("a menu cannot be its own parent");
        }
    }

    public static Menu unchangedParentCheck(Menu candidate, boolean parentExists) {
        if (candidate.parentMenuId() != null && !parentExists) {
            throw new IllegalArgumentException("parent menu " + candidate.parentMenuId() + " does not exist");
        }
        return candidate;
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
