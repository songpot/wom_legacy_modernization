package com.cat.wom.credit.domain;

import java.util.Set;

/**
 * Search fields limited to columns evidenced in the legacy credit model and the POC schema.
 * No new business concept is made searchable.
 */
public record CreditSearchCriteria(
        String primaryIdentity,
        String customerName,
        String creditLimitType,
        CreditStatus status,
        int page,
        int size,
        String sortField,
        boolean ascending
) {

    public static final int MAX_PAGE_SIZE = 100;
    public static final Set<String> SORTABLE_FIELDS = Set.of(
            "id", "primaryIdentity", "customerName", "creditLimitType", "status", "createdAt", "updatedAt");

    public CreditSearchCriteria {
        if (page < 0) {
            throw new IllegalArgumentException("page must be >= 0");
        }
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new IllegalArgumentException("size must be between 1 and " + MAX_PAGE_SIZE);
        }
        if (sortField == null || !SORTABLE_FIELDS.contains(sortField)) {
            throw new IllegalArgumentException("unsupported sort field: " + sortField);
        }
    }
}
