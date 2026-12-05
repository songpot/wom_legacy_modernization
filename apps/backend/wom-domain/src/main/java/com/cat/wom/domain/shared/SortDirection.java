package com.cat.wom.domain.shared;

public enum SortDirection {
    ASC,
    DESC;

    public static SortDirection parse(String value) {
        if (value == null || value.isBlank()) {
            return ASC;
        }
        return switch (value.trim().toUpperCase()) {
            case "ASC", "ASCENDING" -> ASC;
            case "DESC", "DESCENDING" -> DESC;
            default -> throw new IllegalArgumentException("sort direction must be asc or desc");
        };
    }
}
