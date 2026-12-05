package com.cat.wom.application.exception;

/** Deny-by-default authorization failure raised by the application layer. */
public class AccessDeniedException extends ApplicationException {

    public AccessDeniedException(String message) {
        super("FORBIDDEN", message);
    }
}
