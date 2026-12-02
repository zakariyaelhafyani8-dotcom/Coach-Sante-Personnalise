package com.gymtracker.program;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ProgramEditDtos {

    private ProgramEditDtos() {}

    public static class ProgramEditRequest {
        private Integer baseVersionNumber;
        private String notes;
        private List<ProgramEditDay> days = new ArrayList<>();

        public Integer getBaseVersionNumber() { return baseVersionNumber; }
        public void setBaseVersionNumber(Integer baseVersionNumber) { this.baseVersionNumber = baseVersionNumber; }
        public String getNotes() { return notes; }
        public void setNotes(String notes) { this.notes = notes; }
        public List<ProgramEditDay> getDays() { return days; }
        public void setDays(List<ProgramEditDay> days) { this.days = days; }
    }

    public static class ProgramEditDay {
        private Long programDayId;
        private Integer dayIndex;
        private String name;
        private List<String> focusMuscles = new ArrayList<>();
        private List<ProgramEditExercise> exercises = new ArrayList<>();

        public Long getProgramDayId() { return programDayId; }
        public void setProgramDayId(Long programDayId) { this.programDayId = programDayId; }
        public Integer getDayIndex() { return dayIndex; }
        public void setDayIndex(Integer dayIndex) { this.dayIndex = dayIndex; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public List<String> getFocusMuscles() { return focusMuscles; }
        public void setFocusMuscles(List<String> focusMuscles) { this.focusMuscles = focusMuscles; }
        public List<ProgramEditExercise> getExercises() { return exercises; }
        public void setExercises(List<ProgramEditExercise> exercises) { this.exercises = exercises; }
    }

    public static class ProgramEditExercise {
        private Long programExerciseId;
        private Long exerciseId;
        private Integer sets;
        private Integer repsMin;
        private Integer repsMax;
        private Integer rir;
        private Integer restSeconds;

        public Long getProgramExerciseId() { return programExerciseId; }
        public void setProgramExerciseId(Long programExerciseId) { this.programExerciseId = programExerciseId; }
        public Long getExerciseId() { return exerciseId; }
        public void setExerciseId(Long exerciseId) { this.exerciseId = exerciseId; }
        public Integer getSets() { return sets; }
        public void setSets(Integer sets) { this.sets = sets; }
        public Integer getRepsMin() { return repsMin; }
        public void setRepsMin(Integer repsMin) { this.repsMin = repsMin; }
        public Integer getRepsMax() { return repsMax; }
        public void setRepsMax(Integer repsMax) { this.repsMax = repsMax; }
        public Integer getRir() { return rir; }
        public void setRir(Integer rir) { this.rir = rir; }
        public Integer getRestSeconds() { return restSeconds; }
        public void setRestSeconds(Integer restSeconds) { this.restSeconds = restSeconds; }
    }

    public static class ProgramEditIssue {
        private String code;
        private String message;
        private String severity;
        private Integer dayIndex;
        private Long exerciseId;
        private String muscle;

        public ProgramEditIssue() {
        }

        public ProgramEditIssue(String code, String message, String severity) {
            this.code = code;
            this.message = message;
            this.severity = severity;
        }

        public String getCode() { return code; }
        public void setCode(String code) { this.code = code; }
        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
        public String getSeverity() { return severity; }
        public void setSeverity(String severity) { this.severity = severity; }
        public Integer getDayIndex() { return dayIndex; }
        public void setDayIndex(Integer dayIndex) { this.dayIndex = dayIndex; }
        public Long getExerciseId() { return exerciseId; }
        public void setExerciseId(Long exerciseId) { this.exerciseId = exerciseId; }
        public String getMuscle() { return muscle; }
        public void setMuscle(String muscle) { this.muscle = muscle; }

        public ProgramEditIssue atDay(Integer dayIndex) {
            this.dayIndex = dayIndex;
            return this;
        }

        public ProgramEditIssue atExercise(Long exerciseId) {
            this.exerciseId = exerciseId;
            return this;
        }

        public ProgramEditIssue atMuscle(String muscle) {
            this.muscle = muscle;
            return this;
        }
    }

    public static class ProgramEditDiff {
        private int daysAdded;
        private int daysRemoved;
        private int daysRenamed;
        private int daysReordered;
        private int exercisesAdded;
        private int exercisesRemoved;
        private int exercisesReplaced;
        private int exercisesReordered;
        private int prescriptionChanges;

        public int getDaysAdded() { return daysAdded; }
        public void setDaysAdded(int daysAdded) { this.daysAdded = daysAdded; }
        public int getDaysRemoved() { return daysRemoved; }
        public void setDaysRemoved(int daysRemoved) { this.daysRemoved = daysRemoved; }
        public int getDaysRenamed() { return daysRenamed; }
        public void setDaysRenamed(int daysRenamed) { this.daysRenamed = daysRenamed; }
        public int getDaysReordered() { return daysReordered; }
        public void setDaysReordered(int daysReordered) { this.daysReordered = daysReordered; }
        public int getExercisesAdded() { return exercisesAdded; }
        public void setExercisesAdded(int exercisesAdded) { this.exercisesAdded = exercisesAdded; }
        public int getExercisesRemoved() { return exercisesRemoved; }
        public void setExercisesRemoved(int exercisesRemoved) { this.exercisesRemoved = exercisesRemoved; }
        public int getExercisesReplaced() { return exercisesReplaced; }
        public void setExercisesReplaced(int exercisesReplaced) { this.exercisesReplaced = exercisesReplaced; }
        public int getExercisesReordered() { return exercisesReordered; }
        public void setExercisesReordered(int exercisesReordered) { this.exercisesReordered = exercisesReordered; }
        public int getPrescriptionChanges() { return prescriptionChanges; }
        public void setPrescriptionChanges(int prescriptionChanges) { this.prescriptionChanges = prescriptionChanges; }
    }

    public static class ProgramEditPreviewDto {
        private boolean valid;
        private Integer baseVersionNumber;
        private Integer proposedVersionNumber;
        private List<ProgramEditIssue> errors = new ArrayList<>();
        private List<ProgramEditIssue> warnings = new ArrayList<>();
        private Map<String, Integer> weeklyVolumeSets = new LinkedHashMap<>();
        private Map<Integer, Integer> estimatedDurationMinutes = new LinkedHashMap<>();
        private ProgramEditDiff diff = new ProgramEditDiff();

        public boolean isValid() { return valid; }
        public void setValid(boolean valid) { this.valid = valid; }
        public Integer getBaseVersionNumber() { return baseVersionNumber; }
        public void setBaseVersionNumber(Integer baseVersionNumber) { this.baseVersionNumber = baseVersionNumber; }
        public Integer getProposedVersionNumber() { return proposedVersionNumber; }
        public void setProposedVersionNumber(Integer proposedVersionNumber) { this.proposedVersionNumber = proposedVersionNumber; }
        public List<ProgramEditIssue> getErrors() { return errors; }
        public void setErrors(List<ProgramEditIssue> errors) { this.errors = errors; }
        public List<ProgramEditIssue> getWarnings() { return warnings; }
        public void setWarnings(List<ProgramEditIssue> warnings) { this.warnings = warnings; }
        public Map<String, Integer> getWeeklyVolumeSets() { return weeklyVolumeSets; }
        public void setWeeklyVolumeSets(Map<String, Integer> weeklyVolumeSets) { this.weeklyVolumeSets = weeklyVolumeSets; }
        public Map<Integer, Integer> getEstimatedDurationMinutes() { return estimatedDurationMinutes; }
        public void setEstimatedDurationMinutes(Map<Integer, Integer> estimatedDurationMinutes) { this.estimatedDurationMinutes = estimatedDurationMinutes; }
        public ProgramEditDiff getDiff() { return diff; }
        public void setDiff(ProgramEditDiff diff) { this.diff = diff; }
    }
}
