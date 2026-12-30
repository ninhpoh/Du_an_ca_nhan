package com.backend.common.exception;

/**
 * Thrown when a manual itinerary schedule edit violates time conflict rules (BR-006 / ERR-009).
 */
public class ScheduleConflictException extends RuntimeException {

    private final String field;

    public ScheduleConflictException(String message) {
        this("startTime", message);
    }

    public ScheduleConflictException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String getField() {
        return field;
    }
}
