package com.gymtracker;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gymtracker.model.Equipment;
import com.gymtracker.model.Exercise;
import com.gymtracker.model.MuscleGroup;
import com.gymtracker.model.User;
import com.gymtracker.program.ProgramDayExercise;
import com.gymtracker.program.ProgramEditDtos;
import com.gymtracker.program.ProgramEditValidator;
import com.gymtracker.program.ProgramMetrics;
import com.gymtracker.program.ProgramVersion;
import com.gymtracker.program.WorkoutDay;
import com.gymtracker.program.WorkoutProgram;
import com.gymtracker.service.ExerciseService;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

class ProgramEditValidatorTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    private Exercise catalogExercise(Long id, String name, MuscleGroup muscle, Equipment equipment, String level, String category) {
        Exercise exercise = new Exercise(name, muscle, null, equipment, name + " desc", "Instructions");
        exercise.setId(id);
        exercise.setLevel(level);
        exercise.setCategory(category);
        exercise.setImageUrl("https://cdn.example.com/" + id + ".png");
        return exercise;
    }

    private WorkoutProgram program(String constraintsJson) {
        WorkoutProgram program = new WorkoutProgram();
        program.setId(1L);
        program.setExperienceLevel("beginner");
        program.setDaysPerWeek(2);
        program.setCurrentVersionNumber(1);
        program.setGenerationConstraintsJson(constraintsJson);
        return program;
    }

    private ProgramVersion baseVersion(Exercise bench, Exercise row) {
        ProgramVersion version = new ProgramVersion();
        version.setId(10L);
        version.setVersionNumber(1);
        version.setOrigin("AI_GENERATED");

        WorkoutDay day1 = new WorkoutDay();
        day1.setId(100L);
        day1.setDayIndex(1);
        day1.setName("Day 1 - Upper");
        day1.setFocusMuscles("Chest, Back");

        ProgramDayExercise ex1 = new ProgramDayExercise();
        ex1.setId(1000L);
        ex1.setExercise(bench);
        ex1.setExternalExerciseId("kinetic:bench");
        ex1.setExerciseName("Rich AI Bench Press");
        ex1.setDescription("Original rich AI description");
        ex1.setImageUrl("https://ai.example.com/rich-bench.png");
        ex1.setPrimaryMuscles("pectoralis_major");
        ex1.setSecondaryMuscles("triceps_brachii");
        ex1.setEquipment("dumbbell");
        ex1.setLevel("beginner");
        ex1.setIsCompound(true);
        ex1.setOrderIndex(0);
        ex1.setSets(4);
        ex1.setRepsMin(8);
        ex1.setRepsMax(12);
        ex1.setRir(2);
        ex1.setRestSeconds(90);
        ex1.setTempo("3-1-1");
        ex1.setProgressionNote("AI progression cue");
        ex1.setMatched("primary=pectoralis_major");
        day1.addExercise(ex1);

        ProgramDayExercise ex2 = new ProgramDayExercise();
        ex2.setId(1001L);
        ex2.setExercise(row);
        ex2.setExerciseName("Dumbbell Row");
        ex2.setPrimaryMuscles("latissimus_dorsi");
        ex2.setEquipment("dumbbell");
        ex2.setOrderIndex(1);
        ex2.setSets(4);
        ex2.setRepsMin(8);
        ex2.setRepsMax(12);
        ex2.setRir(2);
        ex2.setRestSeconds(90);
        day1.addExercise(ex2);

        version.addDay(day1);
        return version;
    }

    @Test
    void metricsMapsCatalogAndMlMuscleTokensConsistently() {
        assertEquals("back", ProgramMetrics.volumeKey("BACK"));
        assertEquals("back", ProgramMetrics.volumeKey("latissimus_dorsi"));
        assertEquals("core", ProgramMetrics.volumeKey("CORE"));
        assertEquals("legs", ProgramMetrics.volumeKey("LEGS"));
        assertEquals("chest", ProgramMetrics.volumeKey("CHEST"));
    }

    @Test
    void preservesRichMetadataForRetainedExercisesAndAppliesCatalogMetadataForNewOnes() {
        ExerciseService exerciseService = Mockito.mock(ExerciseService.class);
        ProgramEditValidator validator = new ProgramEditValidator(exerciseService, objectMapper);
        User user = new User();
        user.setId(7L);

        Exercise bench = catalogExercise(11L, "Catalog Bench", MuscleGroup.CHEST, Equipment.DUMBBELL, "beginner", "compound");
        Exercise row = catalogExercise(12L, "Catalog Row", MuscleGroup.BACK, Equipment.DUMBBELL, "beginner", "compound");
        Exercise plank = catalogExercise(13L, "Weighted Plank", MuscleGroup.CORE, Equipment.BODYWEIGHT, "beginner", "isolation");
        when(exerciseService.getAccessibleExercise(user, 11L)).thenReturn(bench);
        when(exerciseService.getAccessibleExercise(user, 13L)).thenReturn(plank);

        ProgramVersion base = baseVersion(bench, row);

        ProgramEditDtos.ProgramEditExercise keepBench = new ProgramEditDtos.ProgramEditExercise();
        keepBench.setProgramExerciseId(1000L);
        keepBench.setExerciseId(11L);
        keepBench.setSets(5);
        keepBench.setRepsMin(6);
        keepBench.setRepsMax(10);
        keepBench.setRir(2);
        keepBench.setRestSeconds(120);

        ProgramEditDtos.ProgramEditExercise addPlank = new ProgramEditDtos.ProgramEditExercise();
        addPlank.setExerciseId(13L);
        addPlank.setSets(3);
        addPlank.setRepsMin(12);
        addPlank.setRepsMax(20);
        addPlank.setRir(2);
        addPlank.setRestSeconds(60);

        ProgramEditDtos.ProgramEditDay day = new ProgramEditDtos.ProgramEditDay();
        day.setProgramDayId(100L);
        day.setDayIndex(1);
        day.setName("Day 1 - Upper Renamed");
        day.setExercises(List.of(keepBench, addPlank));

        ProgramEditDtos.ProgramEditRequest request = new ProgramEditDtos.ProgramEditRequest();
        request.setBaseVersionNumber(1);
        request.setDays(List.of(day));

        ProgramEditValidator.ValidationResult result = validator.validate(program(null), base, request, user);

        assertTrue(result.valid());
        assertEquals(2, result.proposedVersion().getVersionNumber());
        assertEquals("USER_EDIT", result.proposedVersion().getOrigin());
        assertEquals(1, result.diff().getDaysRenamed());
        assertEquals(1, result.diff().getExercisesAdded());
        assertEquals(1, result.diff().getExercisesRemoved());
        assertEquals(1, result.diff().getPrescriptionChanges());

        ProgramDayExercise kept = result.proposedVersion().getDays().get(0).getExercises().get(0);
        assertEquals("Rich AI Bench Press", kept.getExerciseName());
        assertEquals("https://ai.example.com/rich-bench.png", kept.getImageUrl());
        assertEquals("3-1-1", kept.getTempo());
        assertEquals("AI progression cue", kept.getProgressionNote());
        assertEquals("pectoralis_major", kept.getPrimaryMuscles());

        ProgramDayExercise added = result.proposedVersion().getDays().get(0).getExercises().get(1);
        assertEquals("Weighted Plank", added.getExerciseName());
        assertEquals("CORE", added.getPrimaryMuscles());
        assertEquals("BODYWEIGHT", added.getEquipment());
        assertEquals(5, result.weeklyVolumeSets().get("chest"));
        assertEquals(3, result.weeklyVolumeSets().get("core"));
    }

    @Test
    void enforcesConstraintsVolumeCeilingAndPrescriptionBounds() {
        ExerciseService exerciseService = Mockito.mock(ExerciseService.class);
        ProgramEditValidator validator = new ProgramEditValidator(exerciseService, objectMapper);
        User user = new User();
        user.setId(7L);

        Exercise bench = catalogExercise(11L, "Dumbbell Press", MuscleGroup.CHEST, Equipment.DUMBBELL, "beginner", "compound");
        Exercise row = catalogExercise(12L, "Barbell Row", MuscleGroup.BACK, Equipment.BARBELL, "advanced", "compound");
        when(exerciseService.getAccessibleExercise(user, 11L)).thenReturn(bench);
        when(exerciseService.getAccessibleExercise(user, 12L)).thenReturn(row);

        ProgramVersion base = baseVersion(bench, row);
        String constraints = "{\"equipmentAvailable\":[\"dumbbell\"],\"excludedEquipment\":[\"barbell\"],\"excludedMuscles\":[\"back\"],\"sessionDurationMinutes\":45}";

        ProgramEditDtos.ProgramEditExercise badPrescription = new ProgramEditDtos.ProgramEditExercise();
        badPrescription.setExerciseId(11L);
        badPrescription.setSets(12);
        badPrescription.setRepsMin(12);
        badPrescription.setRepsMax(8);
        badPrescription.setRir(7);
        badPrescription.setRestSeconds(10);

        ProgramEditDtos.ProgramEditExercise excludedBarbellRow = new ProgramEditDtos.ProgramEditExercise();
        excludedBarbellRow.setExerciseId(12L);
        excludedBarbellRow.setSets(4);
        excludedBarbellRow.setRepsMin(8);
        excludedBarbellRow.setRepsMax(12);
        excludedBarbellRow.setRir(2);
        excludedBarbellRow.setRestSeconds(90);

        ProgramEditDtos.ProgramEditDay day = new ProgramEditDtos.ProgramEditDay();
        day.setDayIndex(1);
        day.setName("Overloaded Day");
        day.setExercises(List.of(badPrescription, excludedBarbellRow));

        ProgramEditDtos.ProgramEditRequest request = new ProgramEditDtos.ProgramEditRequest();
        request.setBaseVersionNumber(1);
        request.setDays(List.of(day));

        ProgramEditValidator.ValidationResult result = validator.validate(program(constraints), base, request, user);

        assertFalse(result.valid());
        List<String> errorCodes = result.errors().stream().map(ProgramEditDtos.ProgramEditIssue::getCode).toList();
        assertTrue(errorCodes.contains("INVALID_SETS"));
        assertTrue(errorCodes.contains("INVALID_REP_RANGE"));
        assertTrue(errorCodes.contains("INVALID_RIR"));
        assertTrue(errorCodes.contains("INVALID_REST"));
        assertTrue(errorCodes.contains("EQUIPMENT_EXCLUDED"));
        assertTrue(errorCodes.contains("EQUIPMENT_UNAVAILABLE"));
        assertTrue(errorCodes.contains("EXCLUDED_MUSCLE"));

        List<String> warningCodes = result.warnings().stream().map(ProgramEditDtos.ProgramEditIssue::getCode).toList();
        assertTrue(warningCodes.contains("LEVEL_MISMATCH"));
    }

    @Test
    void detectsDuplicateBaseDayAndConsecutiveRecoveryWarnings() {
        ExerciseService exerciseService = Mockito.mock(ExerciseService.class);
        ProgramEditValidator validator = new ProgramEditValidator(exerciseService, objectMapper);
        User user = new User();
        user.setId(7L);

        Exercise bench = catalogExercise(11L, "Dumbbell Press", MuscleGroup.CHEST, Equipment.DUMBBELL, "beginner", "compound");
        Exercise row = catalogExercise(12L, "Dumbbell Row", MuscleGroup.BACK, Equipment.DUMBBELL, "beginner", "compound");
        when(exerciseService.getAccessibleExercise(user, 11L)).thenReturn(bench);

        ProgramVersion base = baseVersion(bench, row);

        ProgramEditDtos.ProgramEditExercise chestWork = new ProgramEditDtos.ProgramEditExercise();
        chestWork.setExerciseId(11L);
        chestWork.setSets(5);
        chestWork.setRepsMin(8);
        chestWork.setRepsMax(12);
        chestWork.setRir(2);
        chestWork.setRestSeconds(90);

        ProgramEditDtos.ProgramEditDay d1 = new ProgramEditDtos.ProgramEditDay();
        d1.setProgramDayId(100L);
        d1.setDayIndex(1);
        d1.setName("Day 1");
        d1.setExercises(List.of(chestWork));

        ProgramEditDtos.ProgramEditDay d2 = new ProgramEditDtos.ProgramEditDay();
        d2.setProgramDayId(100L);
        d2.setDayIndex(2);
        d2.setName("Day 2");
        d2.setExercises(List.of(chestWork));

        ProgramEditDtos.ProgramEditRequest request = new ProgramEditDtos.ProgramEditRequest();
        request.setBaseVersionNumber(1);
        request.setDays(List.of(d1, d2));

        ProgramEditValidator.ValidationResult result = validator.validate(program(null), base, request, user);

        assertFalse(result.valid());
        assertTrue(result.errors().stream().anyMatch(e -> "DUPLICATE_PROGRAM_DAY".equals(e.getCode())));
        assertTrue(result.warnings().stream().anyMatch(w -> "CONSECUTIVE_MUSCLE_DAYS".equals(w.getCode())));
    }
}
