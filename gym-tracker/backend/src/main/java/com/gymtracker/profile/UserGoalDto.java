package com.gymtracker.profile;

import jakarta.validation.constraints.NotBlank;
import java.time.LocalDateTime;

public class UserGoalDto {
    private Long id;

    @NotBlank(message = "Goal type is required")
    private String goalType;

    private Double targetWeightKg;
    private Integer dailyCalorieTarget;
    private Integer dailyProteinG;
    private Integer weeklyWorkoutTarget;
    private Boolean active = true;
    private String notes;
    private LocalDateTime createdAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getGoalType() { return goalType; }
    public void setGoalType(String goalType) { this.goalType = goalType; }
    public Double getTargetWeightKg() { return targetWeightKg; }
    public void setTargetWeightKg(Double targetWeightKg) { this.targetWeightKg = targetWeightKg; }
    public Integer getDailyCalorieTarget() { return dailyCalorieTarget; }
    public void setDailyCalorieTarget(Integer dailyCalorieTarget) { this.dailyCalorieTarget = dailyCalorieTarget; }
    public Integer getDailyProteinG() { return dailyProteinG; }
    public void setDailyProteinG(Integer dailyProteinG) { this.dailyProteinG = dailyProteinG; }
    public Integer getWeeklyWorkoutTarget() { return weeklyWorkoutTarget; }
    public void setWeeklyWorkoutTarget(Integer weeklyWorkoutTarget) { this.weeklyWorkoutTarget = weeklyWorkoutTarget; }
    public Boolean getActive() { return active; }
    public void setActive(Boolean active) { this.active = active; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
