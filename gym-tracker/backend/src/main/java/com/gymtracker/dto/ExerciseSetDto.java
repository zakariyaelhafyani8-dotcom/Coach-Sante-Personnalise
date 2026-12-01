package com.gymtracker.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

public class ExerciseSetDto {
    private Long id;

    @NotNull(message = "Set number is required")
    @Min(1)
    private Integer setNumber;

    @NotNull(message = "Weight is required")
    @Min(0)
    private Double weightKg;

    @NotNull(message = "Reps count is required")
    @Min(1)
    private Integer reps;

    private Double rpe;
    private Boolean isWarmup = false;

    public ExerciseSetDto() {}

    public ExerciseSetDto(Long id, Integer setNumber, Double weightKg, Integer reps, Double rpe, Boolean isWarmup) {
        this.id = id;
        this.setNumber = setNumber;
        this.weightKg = weightKg;
        this.reps = reps;
        this.rpe = rpe;
        this.isWarmup = isWarmup != null ? isWarmup : false;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Integer getSetNumber() { return setNumber; }
    public void setSetNumber(Integer setNumber) { this.setNumber = setNumber; }
    public Double getWeightKg() { return weightKg; }
    public void setWeightKg(Double weightKg) { this.weightKg = weightKg; }
    public Integer getReps() { return reps; }
    public void setReps(Integer reps) { this.reps = reps; }
    public Double getRpe() { return rpe; }
    public void setRpe(Double rpe) { this.rpe = rpe; }
    public Boolean getIsWarmup() { return isWarmup; }
    public void setIsWarmup(Boolean warmup) { isWarmup = warmup; }
}
