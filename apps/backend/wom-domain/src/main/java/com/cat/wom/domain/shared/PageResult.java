package com.cat.wom.domain.shared;

import java.util.List;

public record PageResult<T>(List<T> items, long total, int page, int size) {

    public PageResult {
        items = List.copyOf(items);
        if (total < 0) {
            throw new IllegalArgumentException("total must be >= 0");
        }
    }

    public static <T> PageResult<T> empty(PageRequest request) {
        return new PageResult<>(List.of(), 0, request.page(), request.size());
    }
}
