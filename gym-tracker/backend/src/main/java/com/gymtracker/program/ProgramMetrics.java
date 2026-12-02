package com.gymtracker.program;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Shared deterministic metrics used by evaluation, preview and edits.
 * Volume is counted from primary muscles to stay consistent with the
 * existing evaluator and the generator's weekly volume contract.
 */
public final class ProgramMetrics {

    private ProgramMetrics() {}

    public static String volumeKey(String primaryMuscles) {
        if (primaryMuscles == null || primaryMuscles.isBlank()) {
            return "other";
        }
        StringBuilder combined = new StringBuilder();
        for (String part : primaryMuscles.split(",")) {
            if (combined.length() > 0) {
                combined.append(' ');
            }
            combined.append(part.trim().toLowerCase().replace('_', ' '));
        }
        String key = combined.toString();
        if (key.contains("abdomin") || key.contains("oblique") || key.contains("core")) return "core";
        if (key.contains("quad") || key.contains("vastus") || key.contains("rectus femoris")) return "quads";
        if (key.contains("hamstrings") || key.contains("biceps femoris")
                || key.contains("semitendinosus") || key.contains("semimembranosus")) return "hamstrings";
        if (key.contains("glute")) return "glutes";
        if (key.contains("gastrocnem") || key.contains("soleus") || key.contains("calv")
                || key.contains("tibialis")) return "calves";
        if (key.equals("legs") || key.contains("full body")) return key.contains("legs") ? "legs" : "other";
        if (key.contains("latissimus") || key.equals("lats") || key.contains("back")
                || key.contains("trap") || key.contains("rhomboid") || key.contains("erector")) return "back";
        if (key.contains("deltoid") || key.contains("shoulder")) return "shoulders";
        if (key.contains("pectoral") || key.contains("chest")) return "chest";
        if (key.contains("triceps")) return "triceps";
        if (key.contains("biceps") || key.contains("brachialis") || key.contains("brachioradialis")) return "biceps";
        if (key.contains("forearm")) return "forearms";
        return "other";
    }

    public static Map<String, Integer> weeklyVolume(ProgramVersion version) {
        Map<String, Integer> volume = new LinkedHashMap<>();
        if (version == null || version.getDays() == null) {
            return volume;
        }
        for (WorkoutDay day : version.getDays()) {
            if (day.getExercises() == null) {
                continue;
            }
            for (ProgramDayExercise exercise : day.getExercises()) {
                int sets = exercise.getSets() != null ? exercise.getSets() : 0;
                volume.merge(volumeKey(exercise.getPrimaryMuscles()), sets, Integer::sum);
            }
        }
        return volume;
    }

    public static int estimateDurationMinutes(WorkoutDay day) {
        if (day == null || day.getExercises() == null || day.getExercises().isEmpty()) {
            return 0;
        }
        double workSeconds = 0;
        for (ProgramDayExercise exercise : day.getExercises()) {
            int sets = exercise.getSets() != null ? exercise.getSets() : 0;
            int repsMin = exercise.getRepsMin() != null ? exercise.getRepsMin() : 8;
            int repsMax = exercise.getRepsMax() != null ? exercise.getRepsMax() : repsMin;
            int rest = exercise.getRestSeconds() != null ? exercise.getRestSeconds() : 90;
            double averageReps = (repsMin + repsMax) / 2.0;
            workSeconds += sets * (rest + averageReps * 3.0);
        }
        return (int) Math.round(8 + workSeconds / 60.0);
    }

    public static Map<Integer, Integer> estimateDurations(ProgramVersion version) {
        Map<Integer, Integer> durations = new LinkedHashMap<>();
        if (version == null || version.getDays() == null) {
            return durations;
        }
        for (WorkoutDay day : version.getDays()) {
            durations.put(day.getDayIndex(), estimateDurationMinutes(day));
        }
        return durations;
    }
}
