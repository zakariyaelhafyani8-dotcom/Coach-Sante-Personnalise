package com.gymtracker.program;

import java.util.List;

public class ProgramEditValidationException extends RuntimeException {

    private final List<ProgramEditDtos.ProgramEditIssue> errors;

    public ProgramEditValidationException(String message, List<ProgramEditDtos.ProgramEditIssue> errors) {
        super(message);
        this.errors = errors;
    }

    public List<ProgramEditDtos.ProgramEditIssue> getErrors() {
        return errors;
    }
}
