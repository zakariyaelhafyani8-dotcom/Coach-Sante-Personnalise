package com.gymtracker.program;

import com.gymtracker.model.WorkoutSession;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Deterministic evaluation and adaptation rules for an existing program.
 * No ML call is required: adaptation is a local volume/intensity adjustment
 * driven by adherence, completion, difficulty and pain feedback.
 */
public final class ProgramEvaluator {

    private ProgramEvaluator() {}

    public record AdaptationResult(ProgramVersion version,
                                   String reason,
                                   Map<String, Object> changes,
                                   Map<String, Integer> weeklyVolumeSets) {}

    public static ProgramDtos.ProgramEvaluationDto evaluate(WorkoutProgram program,
                                                            ProgramVersion version,
                                                            List<WorkoutSession> sessions,
                                                            List<ProgramFeedback> feedback,
                                                            LocalDate today) {
        ProgramDtos.ProgramEvaluationDto dto = new ProgramDtos.ProgramEvaluationDto();
        dto.setProgramId(program.getId());
        dto.setCurrentVersionNumber(program.getCurrentVersionNumber());

        int days = version != null && version.getDays() != null && !version.getDays().isEmpty()
                ? version.getDays().size()
                : (program.getDaysPerWeek() != null ? program.getDaysPerWeek() : 3);
        int weeks = program.getWeeks() != null ? program.getWeeks() : 4;
        int planned = Math.max(1, days * weeks);
        int completed = sessions != null ? sessions.size() : 0;

        dto.setPlannedSessions(planned);
        dto.setCompletedSessions(completed);
        dto.setAdherencePct(round(Math.min(100.0, completed * 100.0 / planned)));
        dto.setFeedbackCount(feedback != null ? feedback.size() : 0);
        dto.setAverageDifficulty(average(feedback, ProgramFeedback::getDifficulty));
        dto.setAveragePain(average(feedback, ProgramFeedback::getPainLevel));
        dto.setAverageCompletionPct(average(feedback, ProgramFeedback::getCompletionPct));

        LocalDate startDate = program.getStartDate();
        boolean due = startDate != null && !today.isBefore(startDate.plusDays(weeks * 7L));
        dto.setReassessmentDue(due);

        List<String> reasons = new ArrayList<>();
        String recommendation = decide(dto, completed, reasons);
        dto.setRecommendation(recommendation);
        dto.setReasons(reasons);
        return dto;
    }

    private static String decide(ProgramDtos.ProgramEvaluationDto metrics, int completed, List<String> reasons) {
        if (completed == 0 && metrics.getFeedbackCount() == 0) {
            reasons.add("No sessions or feedback recorded yet; keeping the current prescription.");
            return "MAINTAIN";
        }

        double difficulty = metrics.getAverageDifficulty() != null ? metrics.getAverageDifficulty() : 0;
        double pain = metrics.getAveragePain() != null ? metrics.getAveragePain() : 0;
        double completion = metrics.getAverageCompletionPct() != null ? metrics.getAverageCompletionPct() : 100;
        double adherence = metrics.getAdherencePct() != null ? metrics.getAdherencePct() : 0;

        if (pain >= 7) {
            reasons.add("Reported pain is high (>= 7); reduce volume and reassess technique/load.");
            return "DELOAD";
        }
        if (difficulty >= 8.5 && completion < 70) {
            reasons.add("Difficulty is very high while completion is low; prescribe a deload.");
            return "DELOAD";
        }
        if (adherence < 40 && completed >= 2) {
            reasons.add("Adherence is below 40%; reduce weekly volume to make the plan sustainable.");
            return "DELOAD";
        }
        if (difficulty > 0 && difficulty <= 3 && completion >= 85 && adherence >= 70) {
            reasons.add("Difficulty is low with high completion and adherence; progress volume.");
            return "PROGRESS";
        }

        reasons.add("Metrics are within the target range; keep the current prescription.");
        return "MAINTAIN";
    }

    public static AdaptationResult adapt(WorkoutProgram program,
                                         ProgramVersion source,
                                         ProgramDtos.ProgramEvaluationDto evaluation) {
        String recommendation = evaluation.getRecommendation() != null ? evaluation.getRecommendation() : "MAINTAIN";
        ProgramVersion target = new ProgramVersion();
        target.setVersionNumber((source.getVersionNumber() != null ? source.getVersionNumber() : 0) + 1);
        target.setOrigin("AI_ADAPTATION");
        target.setGeneratorVersion(source.getGeneratorVersion());
        target.setSeed(source.getSeed());
        target.setProgressionType(source.getProgressionType());
        target.setDeloadWeek(source.getDeloadWeek());
        target.setAssumptionsJson(source.getAssumptionsJson());

        double loadIncrement = source.getWeeklyLoadIncrementPct() != null ? source.getWeeklyLoadIncrementPct() : 2.5;
        int setIncrement = source.getWeeklySetIncrement() != null ? source.getWeeklySetIncrement() : 1;
        if ("DELOAD".equals(recommendation)) {
            loadIncrement = 0;
            setIncrement = 0;
        } else if ("PROGRESS".equals(recommendation)) {
            setIncrement = Math.max(1, setIncrement);
        }
        target.setWeeklyLoadIncrementPct(loadIncrement);
        target.setWeeklySetIncrement(setIncrement);
        target.setReassessment("Version " + target.getVersionNumber() + " generated after reassessment: "
                + recommendation + ". " + String.join(" ", evaluation.getReasons()));

        Map<String, Integer> volume = new LinkedHashMap<>();
        for (WorkoutDay sourceDay : source.getDays()) {
            WorkoutDay targetDay = new WorkoutDay();
            targetDay.setDayIndex(sourceDay.getDayIndex());
            targetDay.setName(sourceDay.getName());
            targetDay.setFocusMuscles(sourceDay.getFocusMuscles());
            targetDay.setEstimatedDurationMinutes(sourceDay.getEstimatedDurationMinutes());

            for (ProgramDayExercise sourceExercise : sourceDay.getExercises()) {
                ProgramDayExercise targetExercise = copyExercise(sourceExercise);
                applyPrescription(targetExercise, recommendation);
                targetDay.addExercise(targetExercise);
                String key = ProgramMetrics.volumeKey(targetExercise.getPrimaryMuscles());
                volume.merge(key, targetExercise.getSets(), Integer::sum);
            }
            target.addDay(targetDay);
        }

        Map<String, Object> changes = new LinkedHashMap<>();
        changes.put("recommendation", recommendation);
        changes.put("fromVersion", source.getVersionNumber());
        changes.put("toVersion", target.getVersionNumber());
        changes.put("weeklyLoadIncrementPct", loadIncrement);
        changes.put("weeklySetIncrement", setIncrement);
        changes.put("averageDifficulty", evaluation.getAverageDifficulty());
        changes.put("averagePain", evaluation.getAveragePain());
        changes.put("adherencePct", evaluation.getAdherencePct());
        changes.put("reasons", evaluation.getReasons());

        String reason = "Reassessment chose " + recommendation + ": "
                + (evaluation.getReasons() != null ? String.join(" ", evaluation.getReasons()) : "");
        return new AdaptationResult(target, reason, changes, volume);
    }

    private static ProgramDayExercise copyExercise(ProgramDayExercise source) {
        ProgramDayExercise copy = new ProgramDayExercise();
        copy.setExercise(source.getExercise());
        copy.setExternalExerciseId(source.getExternalExerciseId());
        copy.setExerciseName(source.getExerciseName());
        copy.setDescription(source.getDescription());
        copy.setImageUrl(source.getImageUrl());
        copy.setPrimaryMuscles(source.getPrimaryMuscles());
        copy.setSecondaryMuscles(source.getSecondaryMuscles());
        copy.setEquipment(source.getEquipment());
        copy.setLevel(source.getLevel());
        copy.setIsCompound(source.getIsCompound());
        copy.setOrderIndex(source.getOrderIndex());
        copy.setSets(source.getSets());
        copy.setRepsMin(source.getRepsMin());
        copy.setRepsMax(source.getRepsMax());
        copy.setRir(source.getRir());
        copy.setRestSeconds(source.getRestSeconds());
        copy.setTempo(source.getTempo());
        copy.setProgressionNote(source.getProgressionNote());
        copy.setMatched(source.getMatched());
        return copy;
    }

    private static void applyPrescription(ProgramDayExercise exercise, String recommendation) {
        int sets = exercise.getSets() != null ? exercise.getSets() : 3;
        int rir = exercise.getRir() != null ? exercise.getRir() : 2;
        if ("DELOAD".equals(recommendation)) {
            exercise.setSets(Math.max(2, (int) Math.round(sets * 0.6)));
            exercise.setRir(Math.min(5, rir + 1));
            exercise.setRestSeconds(Math.max(45, (exercise.getRestSeconds() != null ? exercise.getRestSeconds() : 90) - 15));
        } else if ("PROGRESS".equals(recommendation)) {
            exercise.setSets(Math.min(6, sets + 1));
        }
    }

    private static Double average(List<ProgramFeedback> feedback,
                                  java.util.function.Function<ProgramFeedback, Integer> extractor) {
        if (feedback == null || feedback.isEmpty()) {
            return null;
        }
        double total = 0;
        int count = 0;
        for (ProgramFeedback item : feedback) {
            Integer value = extractor.apply(item);
            if (value != null) {
                total += value;
                count++;
            }
        }
        return count == 0 ? null : round(total / count);
    }

    private static double round(double value) {
        return Math.round(value * 10.0) / 10.0;
    }
}
