package com.cat.wom.domain.event;

import java.util.Arrays;

/**
 * Legacy {@code EVENT_CLASS_CODE}. Codes are the stored legacy values; labels are
 * the ones the approved UI mock renders.
 */
public enum EventClass {
    QUEUE(-2, "Queue"),
    PROCESS(-1, "Process"),
    SUCCESS(0, "Success"),
    ERROR(1, "Error");

    private final int code;
    private final String label;

    EventClass(int code, String label) {
        this.code = code;
        this.label = label;
    }

    public int code() {
        return code;
    }

    public String label() {
        return label;
    }

    public static EventClass fromCode(long code) {
        return Arrays.stream(values())
                .filter(value -> value.code == code)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("unknown event class code: " + code));
    }

    public static String labelOf(Long code) {
        if (code == null) {
            return null;
        }
        return Arrays.stream(values())
                .filter(value -> value.code == code.intValue())
                .map(EventClass::label)
                .findFirst()
                .orElse("Unknown (" + code + ")");
    }
}
