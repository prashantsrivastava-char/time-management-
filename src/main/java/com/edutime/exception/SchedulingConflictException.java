package com.edutime.exception;

public class SchedulingConflictException extends BusinessValidationException {
    public SchedulingConflictException(String message) {
        super(message);
    }
}
