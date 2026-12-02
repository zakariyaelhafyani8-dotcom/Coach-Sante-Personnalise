package com.gymtracker;

import com.gymtracker.model.WorkoutSession;
import com.gymtracker.program.ProgramDayExercise;
import com.gymtracker.program.ProgramDtos;
import com.gymtracker.program.ProgramEvaluator;
import com.gymtracker.program.ProgramFeedback;
import com.gymtracker.program.ProgramVersion;
import com.gymtracker.program.WorkoutDay;
import com.gymtracker.program.WorkoutProgram;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ProgramEvaluatorTest {

    private WorkoutProgram program() {
        WorkoutProgram program = new WorkoutProgram();
        program.setId(1L);
        program.setDaysPerWeek(2);
        program.setWeeks(4);
        program.setCurrentVersionNumber(1);
        program.setStartDate(LocalDate.now().minusDays(30));
        return program;
    }

    private ProgramVersion version() {
        ProgramVersion version = new ProgramVersion();
        version.setId(10L);
        version.setVersionNumber(1);
        version.setWeeklySetIncrement(1);
        version.setWeeklyLoadIncrementPct(2.5);
        for (int dayIndex = 1; dayIndex <= 2; dayIndex++) {
            WorkoutDay day = new WorkoutDay();
            day.setDayIndex(dayIndex);
            day.setName("Day " + dayIndex);
            ProgramDayExercise exercise = new ProgramDayExercise();
            exercise.setExerciseName("Bench Press");
            exercise.setPrimaryMuscles("pectoralis_major");
            exercise.setSets(4);
            exercise.setRepsMin(6);
            exercise.setRepsMax(10);
            exercise.setRir(2);
            exercise.setRestSeconds(120);
            day.addExercise(exercise);
            version.addDay(day);
        }
        return version;
    }

    private ProgramFeedback feedback(int difficulty, int pain, int completion) {
        ProgramFeedback feedback = new ProgramFeedback();
        feedback.setDifficulty(difficulty);
        feedback.setPainLevel(pain);
        feedback.setCompletionPct(completion);
        return feedback;
    }

    @Test
    void highPainTriggersDeloadAndReassessmentDue() {
        WorkoutProgram program = program();
        ProgramVersion version = version();

        ProgramDtos.ProgramEvaluationDto evaluation = ProgramEvaluator.evaluate(
                program,
                version,
                List.of(new WorkoutSession()),
                List.of(feedback(9, 8, 50)),
                LocalDate.now()
        );

        assertEquals("DELOAD", evaluation.getRecommendation());
        assertTrue(evaluation.getReassessmentDue());
        assertEquals(12.5, evaluation.getAdherencePct());
        assertEquals(1, evaluation.getCompletedSessions());
        assertEquals(8.0, evaluation.getAveragePain());
    }

    @Test
    void lowDifficultyHighCompletionProgressesVolume() {
        ProgramDtos.ProgramEvaluationDto evaluation = ProgramEvaluator.evaluate(
                program(),
                version(),
                List.of(new WorkoutSession(), new WorkoutSession(), new WorkoutSession(),
                        new WorkoutSession(), new WorkoutSession(), new WorkoutSession()),
                List.of(feedback(3, 0, 95)),
                LocalDate.now()
        );

        assertEquals("PROGRESS", evaluation.getRecommendation());
    }

    @Test
    void adaptationCopiesDaysAndAdjustsPrescription() {
        WorkoutProgram program = program();
        ProgramVersion source = version();
        ProgramDtos.ProgramEvaluationDto evaluation = ProgramEvaluator.evaluate(
                program,
                source,
                List.of(new WorkoutSession()),
                List.of(feedback(9, 8, 50)),
                LocalDate.now()
        );

        ProgramEvaluator.AdaptationResult result = ProgramEvaluator.adapt(program, source, evaluation);

        assertEquals(2, result.version().getVersionNumber());
        assertEquals(2, result.version().getDays().size());
        ProgramDayExercise adjusted = result.version().getDays().get(0).getExercises().get(0);
        assertEquals(2, adjusted.getSets());
        assertEquals(3, adjusted.getRir());
        assertEquals(4, result.weeklyVolumeSets().get("chest"));
        assertEquals("DELOAD", result.changes().get("recommendation"));
    }

    @Test
    void noDataMaintainsProgram() {
        ProgramDtos.ProgramEvaluationDto evaluation = ProgramEvaluator.evaluate(
                program(), version(), List.of(), List.of(), LocalDate.now());
        assertEquals("MAINTAIN", evaluation.getRecommendation());
        assertTrue(evaluation.getReassessmentDue());
    }
}
