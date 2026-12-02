package com.gymtracker.program;

public class ProgramVersionConflictException extends RuntimeException {
    public ProgramVersionConflictException(String message) {
        super(message);
    }
}
