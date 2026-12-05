package com.cat.wom.domain.basedata;

import java.time.LocalDateTime;

/**
 * Reference code row. {@code validIndCode} keeps the legacy 0/1 flag; the UI
 * "Enable?" value maps to it. POC delete is a soft delete (flag 0) because the
 * legacy business rule for hard delete is unconfirmed (BACKEND-CLR-07).
 */
public record ReferenceCode(
        long referenceTypeId,
        long referenceCode,
        LocalDateTime lastModified,
        String codeLabel,
        String abbreviation,
        String description,
        long validIndCode,
        Long childReferenceTypeId,
        Long childAttributeTypeId,
        int version) {

    public ReferenceCode {
        codeLabel = require("codeLabel", codeLabel, 255);
        abbreviation = require("abbreviation", abbreviation, 255);
        // "Detail" is optional in the approved Reference Code form; the legacy column
        // is NOT NULL, so a missing detail is stored as an empty string.
        description = description == null ? "" : description.trim();
        if (description.length() > 510) {
            throw new IllegalArgumentException("description must be at most 510 characters");
        }
    }

    public boolean enabled() {
        return validIndCode == 1L;
    }

    private static String require(String field, String value, int maxLength) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(field + " is required");
        }
        String trimmed = value.trim();
        if (trimmed.length() > maxLength) {
            throw new IllegalArgumentException(field + " must be at most " + maxLength + " characters");
        }
        return trimmed;
    }
}
