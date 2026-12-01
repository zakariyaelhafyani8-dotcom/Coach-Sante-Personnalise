package com.gymtracker.dto;

import com.gymtracker.model.MuscleGroup;
import java.time.LocalDate;

public class GrowthDataPointDto {
    private LocalDate date;
    private String exerciseName;
    private MuscleGroup muscleGroup;
    private Double maxWeight;
    private Integer totalReps;
    private Double volumeKg;
    private Double estimated1RM;
    private Integer setsCount;
    private Integer bestReps;

    public GrowthDataPointDto() {}

    public GrowthDataPointDto(LocalDate date, String exerciseName, MuscleGroup muscleGroup,
                              Double maxWeight, Integer totalReps, Double volumeKg,
                              Double estimated1RM, Integer setsCount, Integer bestReps) {
        this.date = date;
        this.exerciseName = exerciseName;
        this.muscleGroup = muscleGroup;
        this.maxWeight = maxWeight;
        this.totalReps = totalReps;
        this.volumeKg = volumeKg;
        this.estimated1RM = estimated1RM;
        this.setsCount = setsCount;
        this.bestReps = bestReps;
    }

    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }
    public String getExerciseName() { return exerciseName; }
    public void setExerciseName(String exerciseName) { this.exerciseName = exerciseName; }
    public MuscleGroup getMuscleGroup() { return muscleGroup; }
    public void setMuscleGroup(MuscleGroup muscleGroup) { this.muscleGroup = muscleGroup; }
    public Double getMaxWeight() { return maxWeight; }
    public void setMaxWeight(Double maxWeight) { this.maxWeight = maxWeight; }
    public Integer getTotalReps() { return totalReps; }
    public void setTotalReps(Integer totalReps) { this.totalReps = totalReps; }
    public Double getVolumeKg() { return volumeKg; }
    public void setVolumeKg(Double volumeKg) { this.volumeKg = volumeKg; }
    public Double getEstimated1RM() { return estimated1RM; }
    public void setEstimated1RM(Double estimated1RM) { this.estimated1RM = estimated1RM; }
    public Integer getSetsCount() { return setsCount; }
    public void setSetsCount(Integer setsCount) { this.setsCount = setsCount; }
    public Integer getBestReps() { return bestReps; }
    public void setBestReps(Integer bestReps) { this.bestReps = bestReps; }
}
