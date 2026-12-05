package com.cat.wom.application.exception;

/**
 * Raised by the placeholder event actions. The approved scope forbids any real
 * processing for ReOrder / Go Next Step / Recallback / SY Fix, so the API must
 * report the gap instead of pretending the action succeeded.
 */
public class PlaceholderActionException extends ApplicationException {

    private final String action;

    public PlaceholderActionException(String action) {
        super("PLACEHOLDER_NOT_IMPLEMENTED",
                action + " is a documented placeholder: no processing, integration call or state change is implemented");
        this.action = action;
    }

    public String action() {
        return action;
    }
}
