package com.gymtracker.foodtracking;

import com.fasterxml.jackson.annotation.JsonAlias;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.NotEmpty;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class MealFromRecommendationRequest {

    @NotNull(message = "Confirmation is required")
    @AssertTrue(message = "Confirmation is required")
    private Boolean confirmed;

    @JsonAlias({"planId"})
    private Long recommendationId;

    @JsonAlias({"recommendationId"})
    private Long planId;

    @NotNull(message = "Meal date is required")
    private LocalDate mealDate;

    @NotNull(message = "Meal type is required")
    private MealType mealType;

    private LocalTime mealTime;
    private String notes;

    @NotEmpty(message = "At least one recommended meal item must be selected")
    @Valid
    private List<RecommendationEntry> entries = new ArrayList<>();

    public Boolean getConfirmed() { return confirmed; }
    public void setConfirmed(Boolean confirmed) { this.confirmed = confirmed; }
    public Long getRecommendationId() { return recommendationId; }
    public void setRecommendationId(Long recommendationId) { this.recommendationId = recommendationId; }
    public Long getPlanId() { return planId; }
    public void setPlanId(Long planId) { this.planId = planId; }
    public Long effectivePlanId() { return recommendationId != null ? recommendationId : planId; }
    public LocalDate getMealDate() { return mealDate; }
    public void setMealDate(LocalDate mealDate) { this.mealDate = mealDate; }
    public MealType getMealType() { return mealType; }
    public void setMealType(MealType mealType) { this.mealType = mealType; }
    public LocalTime getMealTime() { return mealTime; }
    public void setMealTime(LocalTime mealTime) { this.mealTime = mealTime; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public List<RecommendationEntry> getEntries() { return entries; }
    public void setEntries(List<RecommendationEntry> entries) { this.entries = entries; }
}
