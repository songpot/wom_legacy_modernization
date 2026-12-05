package com.cat.wom.application.exception;

public class NotFoundException extends ApplicationException {

    public NotFoundException(String resourceType, Object id) {
        super("NOT_FOUND", resourceType + " " + id + " was not found");
    }
}
