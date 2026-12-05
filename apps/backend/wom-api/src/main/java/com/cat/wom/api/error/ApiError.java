package com.cat.wom.api.error;

import java.time.Instant;
import java.util.List;

/** One error shape for every UI API response. */
public record ApiError(String code, String message, int status, String correlationId, Instant timestamp,
                       List<FieldError> fieldErrors) {

    public record FieldError(String field, String message) {
    }

    public static ApiError of(String code, String message, int status, String correlationId,
                              List<FieldError> fieldErrors) {
        return new ApiError(code, message, status, correlationId, Instant.now(), fieldErrors);
    }
}
