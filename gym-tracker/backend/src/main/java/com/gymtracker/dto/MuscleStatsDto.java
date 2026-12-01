package com.gymtracker.dto;

import com.gymtracker.model.MuscleGroup;

public class MuscleStatsDto {
    private MuscleGroup muscleGroup;
    private String displayName;
    private Integer totalSets = 0;
    private Double totalVolumeKg = 0.0;
    private Double maxWeightKg = 0.0;
    private Integer workoutsCount = 0;
    private String topExercise;

    public MuscleStatsDto() {}

    public MuscleStatsDto(MuscleGroup muscleGroup, String displayName) {
        this.muscleGroup = muscleGroup;
        this.displayName = displayName;
    }

    public MuscleGroup getMuscleGroup() { return muscleGroup; }
    public void setMuscleGroup(MuscleGroup muscleGroup) { this.muscleGroup = muscleGroup; }
    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }
    public Integer getTotalSets() { return totalSets; }
    public void setTotalSets(Integer totalSets) { this.totalSets = totalSets; }
    public Double getTotalVolumeKg() { return totalVolumeKg; }
    public void setTotalVolumeKg(Double totalVolumeKg) { this.totalVolumeKg = totalVolumeKg; }
    public Double getMaxWeightKg() { return maxWeightKg; }
    public void setMaxWeightKg(Double maxWeightKg) { this.maxWeightKg = maxWeightKg; }
    public Integer getWorkoutsCount() { return workoutsCount; }
    public void setWorkoutsCount(Integer workoutsCount) { this.workoutsCount = workoutsCount; }
    public String getTopExercise() { return topExercise; }
    public void setTopExercise(String topExercise) { this.topExercise = topExercise; }
}
