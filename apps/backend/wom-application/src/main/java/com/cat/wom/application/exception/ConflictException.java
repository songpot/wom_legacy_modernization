package com.cat.wom.application.exception;

public class ConflictException extends ApplicationException {

    public ConflictException(String message) {
        super("CONFLICT", message);
    }
}
