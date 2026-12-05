package com.cat.wom.api.error;

import com.cat.wom.application.exception.AccessDeniedException;
import com.cat.wom.application.exception.ApplicationException;
import com.cat.wom.application.exception.ConflictException;
import com.cat.wom.application.exception.NotFoundException;
import com.cat.wom.application.exception.PlaceholderActionException;
import com.cat.wom.application.exception.ValidationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.List;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(NotFoundException.class)
    ResponseEntity<ApiError> notFound(NotFoundException error) {
        return build(HttpStatus.NOT_FOUND, error.code(), error.getMessage(), List.of());
    }

    @ExceptionHandler(ConflictException.class)
    ResponseEntity<ApiError> conflict(ConflictException error) {
        return build(HttpStatus.CONFLICT, error.code(), error.getMessage(), List.of());
    }

    @ExceptionHandler(ValidationException.class)
    ResponseEntity<ApiError> validation(ValidationException error) {
        List<ApiError.FieldError> fields = error.fieldErrors().entrySet().stream()
                .map(entry -> new ApiError.FieldError(entry.getKey(), entry.getValue()))
                .toList();
        return build(HttpStatus.BAD_REQUEST, error.code(), error.getMessage(), fields);
    }

    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<ApiError> forbidden(AccessDeniedException error) {
        return build(HttpStatus.FORBIDDEN, error.code(), error.getMessage(), List.of());
    }

    @ExceptionHandler(PlaceholderActionException.class)
    ResponseEntity<ApiError> placeholder(PlaceholderActionException error) {
        return build(HttpStatus.NOT_IMPLEMENTED, error.code(), error.getMessage(), List.of());
    }

    @ExceptionHandler(IllegalArgumentException.class)
    ResponseEntity<ApiError> illegalArgument(IllegalArgumentException error) {
        return build(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", error.getMessage(), List.of());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ApiError> beanValidation(MethodArgumentNotValidException error) {
        List<ApiError.FieldError> fields = error.getBindingResult().getFieldErrors().stream()
                .map(field -> new ApiError.FieldError(field.getField(), field.getDefaultMessage()))
                .toList();
        return build(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "request validation failed", fields);
    }

    @ExceptionHandler({MissingServletRequestParameterException.class, MethodArgumentTypeMismatchException.class,
            HttpMessageNotReadableException.class})
    ResponseEntity<ApiError> badRequest(Exception error) {
        return build(HttpStatus.BAD_REQUEST, "BAD_REQUEST", error.getMessage(), List.of());
    }

    @ExceptionHandler(org.springframework.web.HttpRequestMethodNotSupportedException.class)
    ResponseEntity<ApiError> methodNotAllowed(Exception error) {
        return build(HttpStatus.METHOD_NOT_ALLOWED, "METHOD_NOT_ALLOWED", error.getMessage(), List.of());
    }

    @ExceptionHandler(org.springframework.web.servlet.resource.NoResourceFoundException.class)
    ResponseEntity<ApiError> noResource(Exception error) {
        return build(HttpStatus.NOT_FOUND, "NOT_FOUND", error.getMessage(), List.of());
    }

    @ExceptionHandler(ApplicationException.class)
    ResponseEntity<ApiError> application(ApplicationException error) {
        return build(HttpStatus.BAD_REQUEST, error.code(), error.getMessage(), List.of());
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ApiError> unexpected(Exception error) {
        log.error("unhandled error", error);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR",
                "an unexpected error occurred; quote the correlation id when reporting it", List.of());
    }

    private static ResponseEntity<ApiError> build(HttpStatus status, String code, String message,
                                                  List<ApiError.FieldError> fields) {
        return ResponseEntity.status(status)
                .body(ApiError.of(code, message, status.value(), MDC.get("correlationId"), fields));
    }
}
