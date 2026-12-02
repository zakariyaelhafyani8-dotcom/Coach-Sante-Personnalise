package com.gymtracker.program;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gymtracker.model.Exercise;
import com.gymtracker.model.User;
import com.gymtracker.service.ExerciseService;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Component
public class ProgramEditValidator {

    private static final int MAX_DAYS = 7;
    private static final int HARD_SESSION_SETS = 35;
    private static final int SOFT_DAILY_MUSCLE_SETS = 10;
    private static final int HARD_WEEKLY_MUSCLE_SETS = 34;

    private final ExerciseService exerciseService;
    private final ObjectMapper objectMapper;

    public ProgramEditValidator(ExerciseService exerciseService, ObjectMapper objectMapper) {
        this.exerciseService = exerciseService;
        this.objectMapper = objectMapper;
    }

    public record ValidationResult(ProgramVersion proposedVersion,
                                   List<ProgramEditDtos.ProgramEditIssue> errors,
                                   List<ProgramEditDtos.ProgramEditIssue> warnings,
                                   Map<String, Integer> weeklyVolumeSets,
                                   Map<Integer, Integer> estimatedDurationMinutes,
                                   ProgramEditDtos.ProgramEditDiff diff,
                                   ProgramEditDtos.ProgramEditRequest request) {

        public boolean valid() {
            return errors.isEmpty();
        }
    }

    public ValidationResult validate(WorkoutProgram program,
                                     ProgramVersion base,
                                     ProgramEditDtos.ProgramEditRequest request,
                                     User user) {
        List<ProgramEditDtos.ProgramEditIssue> errors = new ArrayList<>();
        List<ProgramEditDtos.ProgramEditIssue> warnings = new ArrayList<>();
        ProgramEditDtos.ProgramEditDiff diff = new ProgramEditDtos.ProgramEditDiff();

        ProgramVersion proposed = newVersion(base);
        if (request == null || request.getDays() == null || request.getDays().isEmpty()) {
            addError(errors, "EMPTY_PROGRAM", "A program must contain at least one training day.", null, null);
            return result(proposed, errors, warnings, request, diff);
        }

        List<ProgramEditDtos.ProgramEditDay> requestedDays = request.getDays();
        if (requestedDays.size() > MAX_DAYS) {
            addError(errors, "TOO_MANY_DAYS", "A program cannot contain more than " + MAX_DAYS + " training days.", null, null);
        }

        Map<Integer, ProgramEditDtos.ProgramEditDay> byDayIndex = new LinkedHashMap<>();
        Set<Long> referencedBaseDayIds = new HashSet<>();
        Map<Long, WorkoutDay> baseDayById = new HashMap<>();
        for (WorkoutDay day : base.getDays()) {
            baseDayById.put(day.getId(), day);
        }

        List<ProgramEditDtos.ProgramEditDay> ordered = new ArrayList<>(requestedDays);
        ordered.sort((a, b) -> {
            int ia = a.getDayIndex() != null ? a.getDayIndex() : Integer.MAX_VALUE;
            int ib = b.getDayIndex() != null ? b.getDayIndex() : Integer.MAX_VALUE;
            return Integer.compare(ia, ib);
        });

        for (ProgramEditDtos.ProgramEditDay dayRequest : ordered) {
            Integer dayIndex = dayRequest.getDayIndex();
            if (dayIndex == null || dayIndex < 1 || dayIndex > MAX_DAYS) {
                addError(errors, "INVALID_DAY_INDEX", "Day index must be between 1 and " + MAX_DAYS + ".", dayIndex, null);
                continue;
            }
            if (byDayIndex.putIfAbsent(dayIndex, dayRequest) != null) {
                addError(errors, "DUPLICATE_DAY_INDEX", "Day index " + dayIndex + " is used more than once.", dayIndex, null);
                continue;
            }
            String name = dayRequest.getName() != null ? dayRequest.getName().trim() : "";
            if (name.isEmpty()) {
                addError(errors, "DAY_NAME_REQUIRED", "Every training day needs a name.", dayIndex, null);
            }
            if (dayRequest.getExercises() == null || dayRequest.getExercises().isEmpty()) {
                addError(errors, "DAY_WITHOUT_EXERCISES", "Day " + dayIndex + " must contain at least one exercise.", dayIndex, null);
            }

            WorkoutDay targetDay = new WorkoutDay();
            targetDay.setDayIndex(dayIndex);
            targetDay.setName(name.isEmpty() ? "Day " + dayIndex : name);
            targetDay.setFocusMuscles(csv(dayRequest.getFocusMuscles()));

            WorkoutDay baseDay = dayRequest.getProgramDayId() != null
                    ? baseDayById.get(dayRequest.getProgramDayId()) : null;
            if (dayRequest.getProgramDayId() != null) {
                if (baseDay == null) {
                    addError(errors, "INVALID_PROGRAM_DAY", "Day " + dayIndex + " does not belong to the base version.", dayIndex, null);
                } else if (!referencedBaseDayIds.add(baseDay.getId())) {
                    addError(errors, "DUPLICATE_PROGRAM_DAY", "Base day " + baseDay.getId() + " is referenced more than once.", dayIndex, null);
                } else {
                    if (!Objects.equals(trim(baseDay.getName()), name)) {
                        diff.setDaysRenamed(diff.getDaysRenamed() + 1);
                    }
                    if (!Objects.equals(baseDay.getDayIndex(), dayIndex)) {
                        diff.setDaysReordered(diff.getDaysReordered() + 1);
                    }
                }
            } else {
                diff.setDaysAdded(diff.getDaysAdded() + 1);
            }

            Map<Long, ProgramDayExercise> baseExercisesById = new HashMap<>();
            if (baseDay != null) {
                for (ProgramDayExercise baseExercise : baseDay.getExercises()) {
                    baseExercisesById.put(baseExercise.getId(), baseExercise);
                }
            }

            Set<Long> referencedProgramExerciseIds = new HashSet<>();
            int order = 0;
            List<ProgramEditDtos.ProgramEditExercise> exerciseRequests =
                    dayRequest.getExercises() != null ? dayRequest.getExercises() : List.of();
            for (ProgramEditDtos.ProgramEditExercise exerciseRequest : exerciseRequests) {
                ProgramDayExercise baseExercise = exerciseRequest.getProgramExerciseId() != null
                        ? baseExercisesById.get(exerciseRequest.getProgramExerciseId()) : null;
                if (exerciseRequest.getProgramExerciseId() != null) {
                    if (baseExercise == null) {
                        addError(errors, "INVALID_PROGRAM_EXERCISE",
                                "An exercise in day " + dayIndex + " does not belong to the base version.", dayIndex, exerciseRequest.getExerciseId());
                    } else if (!referencedProgramExerciseIds.add(baseExercise.getId())) {
                        addError(errors, "DUPLICATE_PROGRAM_EXERCISE",
                                "Base exercise " + baseExercise.getId() + " is referenced more than once in day " + dayIndex + ".",
                                dayIndex, exerciseRequest.getExerciseId());
                    }
                }

                validatePrescription(errors, dayIndex, exerciseRequest);
                if (exerciseRequest.getExerciseId() == null) {
                    addError(errors, "EXERCISE_REQUIRED", "Choose a catalog exercise for every slot in day " + dayIndex + ".", dayIndex, null);
                    continue;
                }

                Exercise catalogExercise;
                try {
                    catalogExercise = exerciseService.getAccessibleExercise(user, exerciseRequest.getExerciseId());
                } catch (SecurityException ex) {
                    addError(errors, "EXERCISE_NOT_ACCESSIBLE", "You cannot use exercise " + exerciseRequest.getExerciseId() + ".", dayIndex, exerciseRequest.getExerciseId());
                    continue;
                } catch (IllegalArgumentException ex) {
                    addError(errors, "EXERCISE_NOT_FOUND", "Exercise " + exerciseRequest.getExerciseId() + " was not found.", dayIndex, exerciseRequest.getExerciseId());
                    continue;
                }

                ProgramDayExercise targetExercise = new ProgramDayExercise();
                boolean retained = baseExercise != null
                        && baseExercise.getExercise() != null
                        && Objects.equals(baseExercise.getExercise().getId(), catalogExercise.getId());
                if (retained) {
                    copyBaseMetadata(baseExercise, targetExercise);
                } else {
                    applyCatalogMetadata(catalogExercise, targetExercise);
                }
                targetExercise.setOrderIndex(order++);
                targetExercise.setSets(exerciseRequest.getSets());
                targetExercise.setRepsMin(exerciseRequest.getRepsMin());
                targetExercise.setRepsMax(exerciseRequest.getRepsMax());
                targetExercise.setRir(exerciseRequest.getRir());
                targetExercise.setRestSeconds(exerciseRequest.getRestSeconds());
                targetDay.addExercise(targetExercise);

                if (baseExercise != null) {
                    if (!retained) {
                        diff.setExercisesReplaced(diff.getExercisesReplaced() + 1);
                    } else {
                        if (!Objects.equals(baseExercise.getOrderIndex(), targetExercise.getOrderIndex())) {
                            diff.setExercisesReordered(diff.getExercisesReordered() + 1);
                        }
                        if (prescriptionChanged(baseExercise, targetExercise)) {
                            diff.setPrescriptionChanges(diff.getPrescriptionChanges() + 1);
                        }
                    }
                } else {
                    diff.setExercisesAdded(diff.getExercisesAdded() + 1);
                }
            }

            if (baseDay != null) {
                for (ProgramDayExercise baseExercise : baseDay.getExercises()) {
                    if (!referencedProgramExerciseIds.contains(baseExercise.getId())) {
                        diff.setExercisesRemoved(diff.getExercisesRemoved() + 1);
                    }
                }
            }
            proposed.addDay(targetDay);
        }

        for (WorkoutDay baseDay : base.getDays()) {
            if (!referencedBaseDayIds.contains(baseDay.getId())) {
                diff.setDaysRemoved(diff.getDaysRemoved() + 1);
            }
        }

        for (WorkoutDay day : proposed.getDays()) {
            day.setEstimatedDurationMinutes(ProgramMetrics.estimateDurationMinutes(day));
        }
        Map<String, Integer> volume = ProgramMetrics.weeklyVolume(proposed);
        Map<Integer, Integer> durations = ProgramMetrics.estimateDurations(proposed);
        try {
            proposed.setWeeklyVolumeJson(objectMapper.writeValueAsString(volume));
        } catch (JsonProcessingException ignored) {
            proposed.setWeeklyVolumeJson("{}");
        }

        validateDuplicateExercises(proposed, warnings);
        validateConstraints(program, proposed, errors, warnings);
        validateVolume(program, proposed, volume, errors, warnings);
        validateRecovery(proposed, warnings);

        return new ValidationResult(proposed, errors, warnings, volume, durations, diff, request);
    }

    private ValidationResult result(ProgramVersion proposed,
                                    List<ProgramEditDtos.ProgramEditIssue> errors,
                                    List<ProgramEditDtos.ProgramEditIssue> warnings,
                                    ProgramEditDtos.ProgramEditRequest request,
                                    ProgramEditDtos.ProgramEditDiff diff) {
        return new ValidationResult(proposed, errors, warnings, new LinkedHashMap<>(), new LinkedHashMap<>(), diff, request);
    }

    private ProgramVersion newVersion(ProgramVersion base) {
        ProgramVersion proposed = new ProgramVersion();
        proposed.setVersionNumber((base.getVersionNumber() != null ? base.getVersionNumber() : 0) + 1);
        proposed.setOrigin("USER_EDIT");
        proposed.setGeneratorVersion(base.getGeneratorVersion());
        proposed.setSeed(base.getSeed());
        proposed.setProgressionType(base.getProgressionType());
        proposed.setDeloadWeek(base.getDeloadWeek());
        proposed.setWeeklyLoadIncrementPct(base.getWeeklyLoadIncrementPct());
        proposed.setWeeklySetIncrement(base.getWeeklySetIncrement());
        proposed.setReassessment(base.getReassessment());
        proposed.setAssumptionsJson(base.getAssumptionsJson());
        return proposed;
    }

    private void validatePrescription(List<ProgramEditDtos.ProgramEditIssue> errors, Integer dayIndex,
                                      ProgramEditDtos.ProgramEditExercise exercise) {
        if (exercise == null) {
            addError(errors, "EXERCISE_REQUIRED", "An exercise entry is missing.", dayIndex, null);
            return;
        }
        Long exerciseId = exercise.getExerciseId();
        if (exercise.getSets() == null || exercise.getSets() < 1 || exercise.getSets() > 10) {
            addError(errors, "INVALID_SETS", "Sets must be between 1 and 10.", dayIndex, exerciseId);
        }
        if (exercise.getRepsMin() == null || exercise.getRepsMin() < 1 || exercise.getRepsMin() > 50) {
            addError(errors, "INVALID_REPS_MIN", "Minimum reps must be between 1 and 50.", dayIndex, exerciseId);
        }
        if (exercise.getRepsMax() == null || exercise.getRepsMax() < 1 || exercise.getRepsMax() > 50) {
            addError(errors, "INVALID_REPS_MAX", "Maximum reps must be between 1 and 50.", dayIndex, exerciseId);
        }
        if (exercise.getRepsMin() != null && exercise.getRepsMax() != null
                && exercise.getRepsMax() < exercise.getRepsMin()) {
            addError(errors, "INVALID_REP_RANGE", "Maximum reps cannot be lower than minimum reps.", dayIndex, exerciseId);
        }
        if (exercise.getRir() == null || exercise.getRir() < 0 || exercise.getRir() > 5) {
            addError(errors, "INVALID_RIR", "Target RIR must be between 0 and 5.", dayIndex, exerciseId);
        }
        if (exercise.getRestSeconds() == null || exercise.getRestSeconds() < 30 || exercise.getRestSeconds() > 600) {
            addError(errors, "INVALID_REST", "Rest must be between 30 and 600 seconds.", dayIndex, exerciseId);
        }
    }

    private void copyBaseMetadata(ProgramDayExercise source, ProgramDayExercise target) {
        target.setExercise(source.getExercise());
        target.setExternalExerciseId(source.getExternalExerciseId());
        target.setExerciseName(source.getExerciseName());
        target.setDescription(source.getDescription());
        target.setImageUrl(source.getImageUrl());
        target.setPrimaryMuscles(source.getPrimaryMuscles());
        target.setSecondaryMuscles(source.getSecondaryMuscles());
        target.setEquipment(source.getEquipment());
        target.setLevel(source.getLevel());
        target.setIsCompound(source.getIsCompound());
        target.setTempo(source.getTempo());
        target.setProgressionNote(source.getProgressionNote());
        target.setMatched(source.getMatched());
    }

    private void applyCatalogMetadata(Exercise exercise, ProgramDayExercise target) {
        target.setExercise(exercise);
        target.setExternalExerciseId(exercise.getExternalId());
        target.setExerciseName(exercise.getName());
        target.setDescription(exercise.getDescription());
        target.setImageUrl(exercise.getImageUrl());
        target.setPrimaryMuscles(exercise.getMuscleGroup().name());
        target.setSecondaryMuscles(exercise.getSecondaryMuscle() != null ? exercise.getSecondaryMuscle().name() : null);
        target.setEquipment(exercise.getEquipment().name());
        target.setLevel(exercise.getLevel());
        target.setIsCompound(exercise.getCategory() != null
                && exercise.getCategory().toLowerCase(Locale.ROOT).contains("compound"));
        target.setTempo(null);
        target.setProgressionNote("Double progression: add reps before adding load.");
        target.setMatched("catalog");
    }

    private boolean prescriptionChanged(ProgramDayExercise base, ProgramDayExercise target) {
        return !Objects.equals(base.getSets(), target.getSets())
                || !Objects.equals(base.getRepsMin(), target.getRepsMin())
                || !Objects.equals(base.getRepsMax(), target.getRepsMax())
                || !Objects.equals(base.getRir(), target.getRir())
                || !Objects.equals(base.getRestSeconds(), target.getRestSeconds());
    }

    private void validateDuplicateExercises(ProgramVersion version, List<ProgramEditDtos.ProgramEditIssue> warnings) {
        for (WorkoutDay day : version.getDays()) {
            Set<Long> seen = new HashSet<>();
            for (ProgramDayExercise exercise : day.getExercises()) {
                Long id = exercise.getExercise() != null ? exercise.getExercise().getId() : null;
                if (id != null && !seen.add(id)) {
                    warnings.add(new ProgramEditDtos.ProgramEditIssue(
                            "DUPLICATE_EXERCISE",
                            "Day " + day.getDayIndex() + " repeats " + exercise.getExerciseName() + ".",
                            "WARNING").atDay(day.getDayIndex()).atExercise(id));
                }
            }
        }
    }

    private void validateConstraints(WorkoutProgram program,
                                     ProgramVersion version,
                                     List<ProgramEditDtos.ProgramEditIssue> errors,
                                     List<ProgramEditDtos.ProgramEditIssue> warnings) {
        ProgramDtos.ProgramConstraintsDto constraints = readConstraints(program.getGenerationConstraintsJson());
        List<String> available = constraints != null ? safeList(constraints.getEquipmentAvailable()) : List.of();
        List<String> excludedEquipment = constraints != null ? safeList(constraints.getExcludedEquipment()) : List.of();
        List<String> excludedMuscles = constraints != null ? safeList(constraints.getExcludedMuscles()) : List.of();
        Set<String> availableTokens = normalizeEquipmentSet(available);
        Set<String> excludedTokens = normalizeEquipmentSet(excludedEquipment);

        for (WorkoutDay day : version.getDays()) {
            for (ProgramDayExercise exercise : day.getExercises()) {
                Set<String> equipment = equipmentTokens(exercise.getEquipment());
                if (!excludedTokens.isEmpty() && intersects(equipment, excludedTokens)) {
                    addError(errors, "EQUIPMENT_EXCLUDED",
                            exercise.getExerciseName() + " uses equipment excluded from this program.",
                            day.getDayIndex(), exercise.getExercise() != null ? exercise.getExercise().getId() : null);
                }
                if (!availableTokens.isEmpty()) {
                    if (equipment.isEmpty()) {
                        warnings.add(new ProgramEditDtos.ProgramEditIssue(
                                "EQUIPMENT_UNKNOWN",
                                "Equipment for " + exercise.getExerciseName() + " is unknown; verify it is available.",
                                "WARNING").atDay(day.getDayIndex()));
                    } else if (!intersects(equipment, availableTokens)) {
                        addError(errors, "EQUIPMENT_UNAVAILABLE",
                                exercise.getExerciseName() + " requires equipment that is not available.",
                                day.getDayIndex(), exercise.getExercise() != null ? exercise.getExercise().getId() : null);
                    }
                }
                if (!excludedMuscles.isEmpty() && muscleExcluded(exercise, excludedMuscles)) {
                    addError(errors, "EXCLUDED_MUSCLE",
                            exercise.getExerciseName() + " targets an excluded muscle or injury area.",
                            day.getDayIndex(), exercise.getExercise() != null ? exercise.getExercise().getId() : null);
                }
                String level = exercise.getLevel() != null ? exercise.getLevel().toLowerCase(Locale.ROOT) : "";
                String programLevel = program.getExperienceLevel() != null
                        ? program.getExperienceLevel().toLowerCase(Locale.ROOT) : "";
                if (programLevel.contains("beginner") && level.contains("advanced")) {
                    warnings.add(new ProgramEditDtos.ProgramEditIssue(
                            "LEVEL_MISMATCH",
                            exercise.getExerciseName() + " is marked advanced for a beginner program.",
                            "WARNING").atDay(day.getDayIndex()));
                }
            }
        }
    }

    private void validateVolume(WorkoutProgram program,
                                ProgramVersion version,
                                Map<String, Integer> volume,
                                List<ProgramEditDtos.ProgramEditIssue> errors,
                                List<ProgramEditDtos.ProgramEditIssue> warnings) {
        ExperienceBand band = band(program.getExperienceLevel());
        for (Map.Entry<String, Integer> entry : volume.entrySet()) {
            if ("other".equals(entry.getKey())) {
                continue;
            }
            int sets = entry.getValue();
            int hardMax = Math.min(HARD_WEEKLY_MUSCLE_SETS, band.hardMax());
            if (sets > hardMax) {
                errors.add(new ProgramEditDtos.ProgramEditIssue(
                        "WEEKLY_VOLUME_TOO_HIGH",
                        entry.getKey() + " has " + sets + " weekly sets; the safety ceiling is " + hardMax + ".",
                        "ERROR").atMuscle(entry.getKey()));
            } else if (sets < band.targetMin()) {
                warnings.add(new ProgramEditDtos.ProgramEditIssue(
                        "LOW_WEEKLY_VOLUME",
                        entry.getKey() + " has " + sets + " weekly sets; target is at least " + band.targetMin() + ".",
                        "WARNING").atMuscle(entry.getKey()));
            } else if (sets > band.targetMax()) {
                warnings.add(new ProgramEditDtos.ProgramEditIssue(
                        "HIGH_WEEKLY_VOLUME",
                        entry.getKey() + " has " + sets + " weekly sets; target maximum is " + band.targetMax() + ".",
                        "WARNING").atMuscle(entry.getKey()));
            }
        }

        for (WorkoutDay day : version.getDays()) {
            int totalSets = day.getExercises().stream()
                    .mapToInt(exercise -> exercise.getSets() != null ? exercise.getSets() : 0)
                    .sum();
            if (totalSets > HARD_SESSION_SETS) {
                addError(errors, "SESSION_VOLUME_TOO_HIGH",
                        "Day " + day.getDayIndex() + " has " + totalSets + " sets; keep sessions at or below "
                                + HARD_SESSION_SETS + ".", day.getDayIndex(), null);
            }
            Map<String, Integer> dayVolume = new LinkedHashMap<>();
            for (ProgramDayExercise exercise : day.getExercises()) {
                dayVolume.merge(ProgramMetrics.volumeKey(exercise.getPrimaryMuscles()),
                        exercise.getSets() != null ? exercise.getSets() : 0, Integer::sum);
            }
            for (Map.Entry<String, Integer> entry : dayVolume.entrySet()) {
                if (!"other".equals(entry.getKey()) && entry.getValue() > SOFT_DAILY_MUSCLE_SETS) {
                    warnings.add(new ProgramEditDtos.ProgramEditIssue(
                            "HIGH_DAILY_MUSCLE_VOLUME",
                            "Day " + day.getDayIndex() + " has " + entry.getValue() + " sets for " + entry.getKey() + ".",
                            "WARNING").atDay(day.getDayIndex()).atMuscle(entry.getKey()));
                }
            }
        }

        ProgramDtos.ProgramConstraintsDto constraints = readConstraints(program.getGenerationConstraintsJson());
        if (constraints != null && constraints.getSessionDurationMinutes() != null) {
            int target = constraints.getSessionDurationMinutes();
            int threshold = target + Math.max(15, target / 4);
            for (WorkoutDay day : version.getDays()) {
                int duration = day.getEstimatedDurationMinutes() != null
                        ? day.getEstimatedDurationMinutes() : ProgramMetrics.estimateDurationMinutes(day);
                if (duration > threshold) {
                    warnings.add(new ProgramEditDtos.ProgramEditIssue(
                            "SESSION_DURATION_EXCEEDED",
                            "Day " + day.getDayIndex() + " is estimated at " + duration + " min; target was " + target + " min.",
                            "WARNING").atDay(day.getDayIndex()));
                }
            }
        }
    }

    private void validateRecovery(ProgramVersion version, List<ProgramEditDtos.ProgramEditIssue> warnings) {
        Map<String, List<Integer>> daysByMuscle = new HashMap<>();
        for (WorkoutDay day : version.getDays()) {
            Set<String> muscles = new LinkedHashSet<>();
            for (ProgramDayExercise exercise : day.getExercises()) {
                muscles.add(ProgramMetrics.volumeKey(exercise.getPrimaryMuscles()));
            }
            for (String muscle : muscles) {
                daysByMuscle.computeIfAbsent(muscle, key -> new ArrayList<>()).add(day.getDayIndex());
            }
        }
        for (Map.Entry<String, List<Integer>> entry : daysByMuscle.entrySet()) {
            String muscle = entry.getKey();
            if ("other".equals(muscle)) {
                continue;
            }
            List<Integer> indexes = entry.getValue();
            indexes.sort(Integer::compareTo);
            if (indexes.size() > 3) {
                warnings.add(new ProgramEditDtos.ProgramEditIssue(
                        "HIGH_WEEKLY_FREQUENCY",
                        muscle + " is trained " + indexes.size() + " times per week.",
                        "WARNING").atMuscle(muscle));
            }
            for (int i = 1; i < indexes.size(); i++) {
                if (indexes.get(i) == indexes.get(i - 1) + 1) {
                    warnings.add(new ProgramEditDtos.ProgramEditIssue(
                            "CONSECUTIVE_MUSCLE_DAYS",
                            muscle + " is trained on consecutive day indexes "
                                    + indexes.get(i - 1) + " and " + indexes.get(i) + "; check recovery.",
                            "WARNING").atMuscle(muscle));
                }
            }
        }
    }

    private ProgramDtos.ProgramConstraintsDto readConstraints(String json) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readValue(json, ProgramDtos.ProgramConstraintsDto.class);
        } catch (JsonProcessingException ex) {
            return null;
        }
    }

    private record ExperienceBand(int targetMin, int targetMax, int hardMax) {}

    private ExperienceBand band(String experienceLevel) {
        String value = experienceLevel != null ? experienceLevel.toLowerCase(Locale.ROOT) : "";
        if (value.contains("beginner") || value.contains("novice")) {
            return new ExperienceBand(8, 18, 26);
        }
        if (value.contains("advanced")) {
            return new ExperienceBand(12, 26, HARD_WEEKLY_MUSCLE_SETS);
        }
        return new ExperienceBand(10, 22, 30);
    }

    private Set<String> normalizeEquipmentSet(List<String> values) {
        Set<String> result = new LinkedHashSet<>();
        for (String value : safeList(values)) {
            result.addAll(equipmentTokens(value));
        }
        return result;
    }

    private Set<String> equipmentTokens(String raw) {
        Set<String> tokens = new LinkedHashSet<>();
        if (raw == null || raw.isBlank()) {
            return tokens;
        }
        for (String part : raw.split("[|/,]")) {
            String normalized = normalizeEquipment(part);
            if (!normalized.isBlank()) {
                tokens.add(normalized);
            }
        }
        return tokens;
    }

    private String normalizeEquipment(String raw) {
        String value = raw == null ? "" : raw.trim().toLowerCase(Locale.ROOT).replace('_', ' ').replaceAll("\\s+", " ");
        return switch (value) {
            case "body only", "body weight", "bodyweight" -> "bodyweight";
            case "dumbbells" -> "dumbbell";
            case "kettlebells" -> "kettlebell";
            case "smith machine" -> "machine";
            case "ez bar", "e z bar", "e-z curl bar" -> "ez bar";
            default -> value;
        };
    }

    private boolean intersects(Set<String> left, Set<String> right) {
        for (String item : left) {
            if (right.contains(item)) {
                return true;
            }
        }
        return false;
    }

    private boolean muscleExcluded(ProgramDayExercise exercise, List<String> excludedMuscles) {
        List<String> muscles = new ArrayList<>(splitCsv(exercise.getPrimaryMuscles()));
        muscles.addAll(splitCsv(exercise.getSecondaryMuscles()));
        for (String muscle : muscles) {
            String canonical = canonicalMuscle(muscle);
            for (String excluded : excludedMuscles) {
                String excludedCanonical = canonicalMuscle(excluded);
                if (canonical.equals(excludedCanonical)) {
                    return true;
                }
                if ("back".equals(excludedCanonical)
                        && Set.of("lats", "middle back", "lower back", "traps").contains(canonical)) {
                    return true;
                }
                if ("legs".equals(excludedCanonical)
                        && Set.of("quads", "hamstrings", "glutes", "calves").contains(canonical)) {
                    return true;
                }
            }
        }
        return false;
    }

    private String canonicalMuscle(String raw) {
        String value = raw == null ? "" : raw.trim().toLowerCase(Locale.ROOT).replace('_', ' ').replaceAll("\\s+", " ");
        if (value.equals("lats") || value.equals("lat") || value.contains("latissimus")) return "lats";
        if (value.contains("middle back") || value.contains("rhomboid")) return "middle back";
        if (value.contains("lower back") || value.contains("erector")) return "lower back";
        if (value.contains("trap")) return "traps";
        if (value.contains("delt") || value.contains("shoulder")) return "shoulders";
        if (value.contains("pector") || value.contains("chest")) return "chest";
        if (value.contains("triceps")) return "triceps";
        if (value.contains("hamstring") || value.contains("biceps femoris")
                || value.contains("semitendinosus") || value.contains("semimembranosus")) return "hamstrings";
        if (value.contains("biceps") || value.contains("brachialis") || value.contains("brachioradialis")) return "biceps";
        if (value.contains("quad") || value.contains("vastus") || value.contains("rectus femoris")) return "quads";
        if (value.contains("glute")) return "glutes";
        if (value.contains("gastrocnem") || value.contains("soleus") || value.contains("calv")
                || value.contains("tibialis")) return "calves";
        if (value.contains("abdomin") || value.contains("oblique") || value.equals("core")) return "core";
        if (value.contains("forearm")) return "forearms";
        return value;
    }

    private List<String> splitCsv(String value) {
        List<String> result = new ArrayList<>();
        if (value == null || value.isBlank()) {
            return result;
        }
        for (String part : value.split(",")) {
            if (!part.isBlank()) {
                result.add(part.trim());
            }
        }
        return result;
    }

    private String csv(List<String> values) {
        return values == null || values.isEmpty() ? null : String.join(", ", values);
    }

    private String trim(String value) {
        return value == null ? "" : value.trim();
    }

    private <T> List<T> safeList(List<T> values) {
        return values != null ? values : List.of();
    }

    private void addError(List<ProgramEditDtos.ProgramEditIssue> errors, String code, String message,
                          Integer dayIndex, Long exerciseId) {
        ProgramEditDtos.ProgramEditIssue issue = new ProgramEditDtos.ProgramEditIssue(code, message, "ERROR");
        issue.setDayIndex(dayIndex);
        issue.setExerciseId(exerciseId);
        errors.add(issue);
    }
}
