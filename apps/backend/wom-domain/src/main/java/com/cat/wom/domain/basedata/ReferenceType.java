package com.cat.wom.domain.basedata;

import java.time.LocalDateTime;
import java.util.Objects;

public record ReferenceType(
        long typeId,
        String typeLabel,
        String abbreviation,
        String description,
        LocalDateTime lastModified,
        int version) {

    public ReferenceType {
        typeLabel = require("typeLabel", typeLabel, 255);
        abbreviation = require("abbreviation", abbreviation, 255);
        description = require("description", description, 510);
    }

    public static ReferenceType create(long typeId, String typeLabel, String abbreviation, String description) {
        return new ReferenceType(typeId, typeLabel, abbreviation, description, LocalDateTime.now(), 0);
    }

    private static String require(String field, String value, int maxLength) {
        if (value == null) {
            throw new IllegalArgumentException(field + " is required");
        }
        String trimmed = value.trim();
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException(field + " is required");
        }
        if (trimmed.length() > maxLength) {
            throw new IllegalArgumentException(field + " must be at most " + maxLength + " characters");
        }
        return trimmed;
    }
}
