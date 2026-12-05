package com.cat.wom.application.exception;

/** Base class for errors that the API layer translates into the standard error model. */
public class ApplicationException extends RuntimeException {

    private final String code;

    public ApplicationException(String code, String message) {
        super(message);
        this.code = code;
    }

    public String code() {
        return code;
    }
}
