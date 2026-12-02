package com.gymtracker.program;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public final class ProgramDtos {

    private ProgramDtos() {}

    public static class ProgramSummaryDto {
        private Long id;
        private String title;
        private String goal;
        private String split;
        private Integer daysPerWeek;
        private Integer weeks;
        private String status;
        private Integer currentVersionNumber;
        private Integer totalExercises;
        private Map<String, Integer> weeklyVolumeSets;
        private LocalDate startDate;
        private LocalDateTime createdAt;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getGoal() { return goal; }
        public void setGoal(String goal) { this.goal = goal; }
        public String getSplit() { return split; }
        public void setSplit(String split) { this.split = split; }
        public Integer getDaysPerWeek() { return daysPerWeek; }
        public void setDaysPerWeek(Integer daysPerWeek) { this.daysPerWeek = daysPerWeek; }
        public Integer getWeeks() { return weeks; }
        public void setWeeks(Integer weeks) { this.weeks = weeks; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public Integer getCurrentVersionNumber() { return currentVersionNumber; }
        public void setCurrentVersionNumber(Integer currentVersionNumber) { this.currentVersionNumber = currentVersionNumber; }
        public Integer getTotalExercises() { return totalExercises; }
        public void setTotalExercises(Integer totalExercises) { this.totalExercises = totalExercises; }
        public Map<String, Integer> getWeeklyVolumeSets() { return weeklyVolumeSets; }
        public void setWeeklyVolumeSets(Map<String, Integer> weeklyVolumeSets) { this.weeklyVolumeSets = weeklyVolumeSets; }
        public LocalDate getStartDate() { return startDate; }
        public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    }

    public static class ProgramDto {
        private Long id;
        private String title;
        private String goal;
        private String experienceLevel;
        private String split;
        private Integer daysPerWeek;
        private Integer weeks;
        private String status;
        private String source;
        private Integer currentVersionNumber;
        private String generatorVersion;
        private Long seed;
        private LocalDate startDate;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
        private ProgramConstraintsDto constraints;
        private ProgramVersionDto version;
        private List<ProgramVersionDto> versions;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getGoal() { return goal; }
        public void setGoal(String goal) { this.goal = goal; }
        public String getExperienceLevel() { return experienceLevel; }
        public void setExperienceLevel(String experienceLevel) { this.experienceLevel = experienceLevel; }
        public String getSplit() { return split; }
        public void setSplit(String split) { this.split = split; }
        public Integer getDaysPerWeek() { return daysPerWeek; }
        public void setDaysPerWeek(Integer daysPerWeek) { this.daysPerWeek = daysPerWeek; }
        public Integer getWeeks() { return weeks; }
        public void setWeeks(Integer weeks) { this.weeks = weeks; }
        public String getStatus() { return status; }
        public void setStatus(String status) { this.status = status; }
        public String getSource() { return source; }
        public void setSource(String source) { this.source = source; }
        public Integer getCurrentVersionNumber() { return currentVersionNumber; }
        public void setCurrentVersionNumber(Integer currentVersionNumber) { this.currentVersionNumber = currentVersionNumber; }
        public String getGeneratorVersion() { return generatorVersion; }
        public void setGeneratorVersion(String generatorVersion) { this.generatorVersion = generatorVersion; }
        public Long getSeed() { return seed; }
        public void setSeed(Long seed) { this.seed = seed; }
        public LocalDate getStartDate() { return startDate; }
        public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
        public LocalDateTime getUpdatedAt() { return updatedAt; }
        public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
        public ProgramConstraintsDto getConstraints() { return constraints; }
        public void setConstraints(ProgramConstraintsDto constraints) { this.constraints = constraints; }
        public ProgramVersionDto getVersion() { return version; }
        public void setVersion(ProgramVersionDto version) { this.version = version; }
        public List<ProgramVersionDto> getVersions() { return versions; }
        public void setVersions(List<ProgramVersionDto> versions) { this.versions = versions; }
    }

    public static class ProgramVersionDto {
        private Long id;
        private Integer versionNumber;
        private String origin;
        private String generatorVersion;
        private Long seed;
        private String progressionType;
        private Integer deloadWeek;
        private Double weeklyLoadIncrementPct;
        private Integer weeklySetIncrement;
        private String reassessment;
        private Map<String, Integer> weeklyVolumeSets;
        private List<String> assumptions;
        private String notes;
        private List<ProgramDayDto> days;
        private LocalDateTime createdAt;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Integer getVersionNumber() { return versionNumber; }
        public void setVersionNumber(Integer versionNumber) { this.versionNumber = versionNumber; }
        public String getOrigin() { return origin; }
        public void setOrigin(String origin) { this.origin = origin; }
        public String getGeneratorVersion() { return generatorVersion; }
        public void setGeneratorVersion(String generatorVersion) { this.generatorVersion = generatorVersion; }
        public Long getSeed() { return seed; }
        public void setSeed(Long seed) { this.seed = seed; }
        public String getProgressionType() { return progressionType; }
        public void setProgressionType(String progressionType) { this.progressionType = progressionType; }
        public Integer getDeloadWeek() { return deloadWeek; }
        public void setDeloadWeek(Integer deloadWeek) { this.deloadWeek = deloadWeek; }
        public Double getWeeklyLoadIncrementPct() { return weeklyLoadIncrementPct; }
        public void setWeeklyLoadIncrementPct(Double weeklyLoadIncrementPct) { this.weeklyLoadIncrementPct = weeklyLoadIncrementPct; }
        public Integer getWeeklySetIncrement() { return weeklySetIncrement; }
        public void setWeeklySetIncrement(Integer weeklySetIncrement) { this.weeklySetIncrement = weeklySetIncrement; }
        public String getReassessment() { return reassessment; }
        public void setReassessment(String reassessment) { this.reassessment = reassessment; }
        public Map<String, Integer> getWeeklyVolumeSets() { return weeklyVolumeSets; }
        public void setWeeklyVolumeSets(Map<String, Integer> weeklyVolumeSets) { this.weeklyVolumeSets = weeklyVolumeSets; }
        public List<String> getAssumptions() { return assumptions; }
        public void setAssumptions(List<String> assumptions) { this.assumptions = assumptions; }
        public String getNotes() { return notes; }
        public void setNotes(String notes) { this.notes = notes; }
        public List<ProgramDayDto> getDays() { return days; }
        public void setDays(List<ProgramDayDto> days) { this.days = days; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    }

    public static class ProgramDayDto {
        private Long id;
        private Integer dayIndex;
        private String name;
        private List<String> focusMuscles;
        private Integer estimatedDurationMinutes;
        private List<ProgramExerciseDto> exercises;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Integer getDayIndex() { return dayIndex; }
        public void setDayIndex(Integer dayIndex) { this.dayIndex = dayIndex; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public List<String> getFocusMuscles() { return focusMuscles; }
        public void setFocusMuscles(List<String> focusMuscles) { this.focusMuscles = focusMuscles; }
        public Integer getEstimatedDurationMinutes() { return estimatedDurationMinutes; }
        public void setEstimatedDurationMinutes(Integer estimatedDurationMinutes) { this.estimatedDurationMinutes = estimatedDurationMinutes; }
        public List<ProgramExerciseDto> getExercises() { return exercises; }
        public void setExercises(List<ProgramExerciseDto> exercises) { this.exercises = exercises; }
    }

    public static class ProgramExerciseDto {
        private Long id;
        private Long exerciseId;
        private String externalExerciseId;
        private String exerciseName;
        private String description;
        private String imageUrl;
        private List<String> primaryMuscles;
        private List<String> secondaryMuscles;
        private String equipment;
        private String level;
        private Boolean isCompound;
        private Integer orderIndex;
        private Integer sets;
        private Integer repsMin;
        private Integer repsMax;
        private Integer rir;
        private Integer restSeconds;
        private String tempo;
        private String progressionNote;
        private String matched;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Long getExerciseId() { return exerciseId; }
        public void setExerciseId(Long exerciseId) { this.exerciseId = exerciseId; }
        public String getExternalExerciseId() { return externalExerciseId; }
        public void setExternalExerciseId(String externalExerciseId) { this.externalExerciseId = externalExerciseId; }
        public String getExerciseName() { return exerciseName; }
        public void setExerciseName(String exerciseName) { this.exerciseName = exerciseName; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public String getImageUrl() { return imageUrl; }
        public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
        public List<String> getPrimaryMuscles() { return primaryMuscles; }
        public void setPrimaryMuscles(List<String> primaryMuscles) { this.primaryMuscles = primaryMuscles; }
        public List<String> getSecondaryMuscles() { return secondaryMuscles; }
        public void setSecondaryMuscles(List<String> secondaryMuscles) { this.secondaryMuscles = secondaryMuscles; }
        public String getEquipment() { return equipment; }
        public void setEquipment(String equipment) { this.equipment = equipment; }
        public String getLevel() { return level; }
        public void setLevel(String level) { this.level = level; }
        public Boolean getIsCompound() { return isCompound; }
        public void setIsCompound(Boolean isCompound) { this.isCompound = isCompound; }
        public Integer getOrderIndex() { return orderIndex; }
        public void setOrderIndex(Integer orderIndex) { this.orderIndex = orderIndex; }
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
        public String getTempo() { return tempo; }
        public void setTempo(String tempo) { this.tempo = tempo; }
        public String getProgressionNote() { return progressionNote; }
        public void setProgressionNote(String progressionNote) { this.progressionNote = progressionNote; }
        public String getMatched() { return matched; }
        public void setMatched(String matched) { this.matched = matched; }
    }

    public static class ProgramFeedbackRequest {
        @Min(1) @Max(10)
        private Integer difficulty;
        @Min(0) @Max(10)
        private Integer painLevel;
        @Min(0) @Max(100)
        private Integer completionPct;
        private Integer weekIndex;
        private Integer dayIndex;
        private Long workoutSessionId;
        private String notes;

        public Integer getDifficulty() { return difficulty; }
        public void setDifficulty(Integer difficulty) { this.difficulty = difficulty; }
        public Integer getPainLevel() { return painLevel; }
        public void setPainLevel(Integer painLevel) { this.painLevel = painLevel; }
        public Integer getCompletionPct() { return completionPct; }
        public void setCompletionPct(Integer completionPct) { this.completionPct = completionPct; }
        public Integer getWeekIndex() { return weekIndex; }
        public void setWeekIndex(Integer weekIndex) { this.weekIndex = weekIndex; }
        public Integer getDayIndex() { return dayIndex; }
        public void setDayIndex(Integer dayIndex) { this.dayIndex = dayIndex; }
        public Long getWorkoutSessionId() { return workoutSessionId; }
        public void setWorkoutSessionId(Long workoutSessionId) { this.workoutSessionId = workoutSessionId; }
        public String getNotes() { return notes; }
        public void setNotes(String notes) { this.notes = notes; }
    }

    public static class ProgramFeedbackDto {
        private Long id;
        private Long programId;
        private Integer weekIndex;
        private Integer dayIndex;
        private Integer difficulty;
        private Integer painLevel;
        private Integer completionPct;
        private String notes;
        private LocalDateTime createdAt;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Long getProgramId() { return programId; }
        public void setProgramId(Long programId) { this.programId = programId; }
        public Integer getWeekIndex() { return weekIndex; }
        public void setWeekIndex(Integer weekIndex) { this.weekIndex = weekIndex; }
        public Integer getDayIndex() { return dayIndex; }
        public void setDayIndex(Integer dayIndex) { this.dayIndex = dayIndex; }
        public Integer getDifficulty() { return difficulty; }
        public void setDifficulty(Integer difficulty) { this.difficulty = difficulty; }
        public Integer getPainLevel() { return painLevel; }
        public void setPainLevel(Integer painLevel) { this.painLevel = painLevel; }
        public Integer getCompletionPct() { return completionPct; }
        public void setCompletionPct(Integer completionPct) { this.completionPct = completionPct; }
        public String getNotes() { return notes; }
        public void setNotes(String notes) { this.notes = notes; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    }

    public static class ProgramEvaluationDto {
        private Long programId;
        private Integer currentVersionNumber;
        private Integer plannedSessions;
        private Integer completedSessions;
        private Double adherencePct;
        private Integer feedbackCount;
        private Double averageDifficulty;
        private Double averagePain;
        private Double averageCompletionPct;
        private Boolean reassessmentDue;
        private String recommendation;
        private List<String> reasons;

        public Long getProgramId() { return programId; }
        public void setProgramId(Long programId) { this.programId = programId; }
        public Integer getCurrentVersionNumber() { return currentVersionNumber; }
        public void setCurrentVersionNumber(Integer currentVersionNumber) { this.currentVersionNumber = currentVersionNumber; }
        public Integer getPlannedSessions() { return plannedSessions; }
        public void setPlannedSessions(Integer plannedSessions) { this.plannedSessions = plannedSessions; }
        public Integer getCompletedSessions() { return completedSessions; }
        public void setCompletedSessions(Integer completedSessions) { this.completedSessions = completedSessions; }
        public Double getAdherencePct() { return adherencePct; }
        public void setAdherencePct(Double adherencePct) { this.adherencePct = adherencePct; }
        public Integer getFeedbackCount() { return feedbackCount; }
        public void setFeedbackCount(Integer feedbackCount) { this.feedbackCount = feedbackCount; }
        public Double getAverageDifficulty() { return averageDifficulty; }
        public void setAverageDifficulty(Double averageDifficulty) { this.averageDifficulty = averageDifficulty; }
        public Double getAveragePain() { return averagePain; }
        public void setAveragePain(Double averagePain) { this.averagePain = averagePain; }
        public Double getAverageCompletionPct() { return averageCompletionPct; }
        public void setAverageCompletionPct(Double averageCompletionPct) { this.averageCompletionPct = averageCompletionPct; }
        public Boolean getReassessmentDue() { return reassessmentDue; }
        public void setReassessmentDue(Boolean reassessmentDue) { this.reassessmentDue = reassessmentDue; }
        public String getRecommendation() { return recommendation; }
        public void setRecommendation(String recommendation) { this.recommendation = recommendation; }
        public List<String> getReasons() { return reasons; }
        public void setReasons(List<String> reasons) { this.reasons = reasons; }
    }

    public static class ProgramAdaptationDto {
        private Long id;
        private Integer fromVersion;
        private Integer toVersion;
        private String origin;
        private String reason;
        private String changesJson;
        private LocalDateTime createdAt;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Integer getFromVersion() { return fromVersion; }
        public void setFromVersion(Integer fromVersion) { this.fromVersion = fromVersion; }
        public Integer getToVersion() { return toVersion; }
        public void setToVersion(Integer toVersion) { this.toVersion = toVersion; }
        public String getOrigin() { return origin; }
        public void setOrigin(String origin) { this.origin = origin; }
        public String getReason() { return reason; }
        public void setReason(String reason) { this.reason = reason; }
        public String getChangesJson() { return changesJson; }
        public void setChangesJson(String changesJson) { this.changesJson = changesJson; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    }

    public static class ProgramConstraintsDto {
        private Integer sessionDurationMinutes;
        private Integer daysPerWeek;
        private List<String> equipmentAvailable;
        private List<String> excludedEquipment;
        private List<String> excludedMuscles;

        public Integer getSessionDurationMinutes() { return sessionDurationMinutes; }
        public void setSessionDurationMinutes(Integer sessionDurationMinutes) { this.sessionDurationMinutes = sessionDurationMinutes; }
        public Integer getDaysPerWeek() { return daysPerWeek; }
        public void setDaysPerWeek(Integer daysPerWeek) { this.daysPerWeek = daysPerWeek; }
        public List<String> getEquipmentAvailable() { return equipmentAvailable; }
        public void setEquipmentAvailable(List<String> equipmentAvailable) { this.equipmentAvailable = equipmentAvailable; }
        public List<String> getExcludedEquipment() { return excludedEquipment; }
        public void setExcludedEquipment(List<String> excludedEquipment) { this.excludedEquipment = excludedEquipment; }
        public List<String> getExcludedMuscles() { return excludedMuscles; }
        public void setExcludedMuscles(List<String> excludedMuscles) { this.excludedMuscles = excludedMuscles; }
    }
}
