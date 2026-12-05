package com.cat.wom.domain.shared;

import java.util.Objects;

/**
 * Paging request that is independent of any persistence technology.
 *
 * <p>Legacy UI shows 10/20/50/100 rows per page and loads at most one lot of 250
 * rows; the API caps page size at {@link #MAX_SIZE} so a caller cannot request an
 * unbounded export through the search endpoint.
 */
public record PageRequest(int page, int size, String sortField, SortDirection direction) {

    public static final int MAX_SIZE = 250;
    public static final int DEFAULT_SIZE = 10;

    public PageRequest {
        if (page < 0) {
            throw new IllegalArgumentException("page must be >= 0");
        }
        if (size < 1 || size > MAX_SIZE) {
            throw new IllegalArgumentException("size must be between 1 and " + MAX_SIZE);
        }
        Objects.requireNonNull(direction, "direction");
    }

    public static PageRequest of(Integer page, Integer size, String sortField, String sortDirection) {
        return new PageRequest(
                page == null ? 0 : page,
                size == null ? DEFAULT_SIZE : size,
                sortField == null || sortField.isBlank() ? null : sortField,
                SortDirection.parse(sortDirection));
    }

    public long offset() {
        return (long) page * size;
    }
}
