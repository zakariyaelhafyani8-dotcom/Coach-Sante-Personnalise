package com.gymtracker.dto;

import com.gymtracker.model.MuscleGroup;
import java.time.LocalDate;

public class PersonalRecordDto {
    private String exerciseName;
    private MuscleGroup muscleGroup;
    private Double maxWeightKg;
    private Integer repsAtMaxWeight;
    private Double maxVolumeKg;
    private LocalDate achievedDate;

    public PersonalRecordDto() {}

    public PersonalRecordDto(String exerciseName, MuscleGroup muscleGroup, Double maxWeightKg,
                             Integer repsAtMaxWeight, Double maxVolumeKg, LocalDate achievedDate) {
        this.exerciseName = exerciseName;
        this.muscleGroup = muscleGroup;
        this.maxWeightKg = maxWeightKg;
        this.repsAtMaxWeight = repsAtMaxWeight;
        this.maxVolumeKg = maxVolumeKg;
        this.achievedDate = achievedDate;
    }

    public String getExerciseName() { return exerciseName; }
    public void setExerciseName(String exerciseName) { this.exerciseName = exerciseName; }
    public MuscleGroup getMuscleGroup() { return muscleGroup; }
    public void setMuscleGroup(MuscleGroup muscleGroup) { this.muscleGroup = muscleGroup; }
    public Double getMaxWeightKg() { return maxWeightKg; }
    public void setMaxWeightKg(Double maxWeightKg) { this.maxWeightKg = maxWeightKg; }
    public Integer getRepsAtMaxWeight() { return repsAtMaxWeight; }
    public void setRepsAtMaxWeight(Integer repsAtMaxWeight) { this.repsAtMaxWeight = repsAtMaxWeight; }
    public Double getMaxVolumeKg() { return maxVolumeKg; }
    public void setMaxVolumeKg(Double maxVolumeKg) { this.maxVolumeKg = maxVolumeKg; }
    public LocalDate getAchievedDate() { return achievedDate; }
    public void setAchievedDate(LocalDate achievedDate) { this.achievedDate = achievedDate; }
}
