package com.gymtracker.profile;

import java.time.LocalDateTime;

public class HealthProfileDto {
    private Long id;
    private Long userId;
    private String email;
    private String fullName;
    private Integer age;
    private String gender;
    private Double heightCm;
    private Double weightKg;
    private Double targetWeightKg;
    private String fitnessGoal;
    private String experienceLevel;
    private String activityLevel;
    private Integer physicalActivityScore;
    private String dietaryPreference;
    private Double sleepGoalHours;
    private Integer restingHeartRate;
    private String sleepDisorder;
    private String occupation;
    private Double bmi;
    private String bmiCategory;
    private LocalDateTime updatedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public Integer getAge() { return age; }
    public void setAge(Integer age) { this.age = age; }
    public String getGender() { return gender; }
    public void setGender(String gender) { this.gender = gender; }
    public Double getHeightCm() { return heightCm; }
    public void setHeightCm(Double heightCm) { this.heightCm = heightCm; }
    public Double getWeightKg() { return weightKg; }
    public void setWeightKg(Double weightKg) { this.weightKg = weightKg; }
    public Double getTargetWeightKg() { return targetWeightKg; }
    public void setTargetWeightKg(Double targetWeightKg) { this.targetWeightKg = targetWeightKg; }
    public String getFitnessGoal() { return fitnessGoal; }
    public void setFitnessGoal(String fitnessGoal) { this.fitnessGoal = fitnessGoal; }
    public String getExperienceLevel() { return experienceLevel; }
    public void setExperienceLevel(String experienceLevel) { this.experienceLevel = experienceLevel; }
    public String getActivityLevel() { return activityLevel; }
    public void setActivityLevel(String activityLevel) { this.activityLevel = activityLevel; }
    public Integer getPhysicalActivityScore() { return physicalActivityScore; }
    public void setPhysicalActivityScore(Integer physicalActivityScore) { this.physicalActivityScore = physicalActivityScore; }
    public String getDietaryPreference() { return dietaryPreference; }
    public void setDietaryPreference(String dietaryPreference) { this.dietaryPreference = dietaryPreference; }
    public Double getSleepGoalHours() { return sleepGoalHours; }
    public void setSleepGoalHours(Double sleepGoalHours) { this.sleepGoalHours = sleepGoalHours; }
    public Integer getRestingHeartRate() { return restingHeartRate; }
    public void setRestingHeartRate(Integer restingHeartRate) { this.restingHeartRate = restingHeartRate; }
    public String getSleepDisorder() { return sleepDisorder; }
    public void setSleepDisorder(String sleepDisorder) { this.sleepDisorder = sleepDisorder; }
    public String getOccupation() { return occupation; }
    public void setOccupation(String occupation) { this.occupation = occupation; }
    public Double getBmi() { return bmi; }
    public void setBmi(Double bmi) { this.bmi = bmi; }
    public String getBmiCategory() { return bmiCategory; }
    public void setBmiCategory(String bmiCategory) { this.bmiCategory = bmiCategory; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
