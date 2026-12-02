package com.gymtracker.program;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Optional monthly reassessment hook. Disabled by default so that program
 * versions only change when the user (or API caller) explicitly asks for it.
 */
@Component
@ConditionalOnProperty(name = "app.programs.auto-reassess-enabled", havingValue = "true")
public class ProgramReassessmentJob {

    private static final Logger log = LoggerFactory.getLogger(ProgramReassessmentJob.class);

    private final WorkoutProgramRepository programRepository;
    private final ProgramService programService;

    public ProgramReassessmentJob(WorkoutProgramRepository programRepository,
                                  ProgramService programService) {
        this.programRepository = programRepository;
        this.programService = programService;
    }

    @Scheduled(cron = "${app.programs.reassessment-cron:0 0 3 * * *}")
    @Transactional
    public void reassessDuePrograms() {
        for (WorkoutProgram program : programRepository.findByStatus("ACTIVE")) {
            try {
                ProgramDtos.ProgramEvaluationDto evaluation =
                        programService.evaluateProgram(program.getUser(), program.getId());
                if (Boolean.TRUE.equals(evaluation.getReassessmentDue())) {
                    programService.reassessProgram(program.getUser(), program.getId());
                    log.info("Auto-reassessed program {} for user {}", program.getId(), program.getUser().getId());
                }
            } catch (RuntimeException ex) {
                log.warn("Could not auto-reassess program {}: {}", program.getId(), ex.getMessage());
            }
        }
    }
}
