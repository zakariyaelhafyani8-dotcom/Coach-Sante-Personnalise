package com.gymtracker.foodtracking;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class CreateMealRequest {

    @NotNull(message = "Meal type is required")
    private MealType mealType;

    @NotNull(message = "Meal date is required")
    private LocalDate mealDate;

    private LocalTime mealTime;

    @Size(max = 10000, message = "Notes are too long")
    private String notes;

    @Valid
    private List<CreateFoodEntryRequest> entries = new ArrayList<>();

    public MealType getMealType() { return mealType; }
    public void setMealType(MealType mealType) { this.mealType = mealType; }
    public LocalDate getMealDate() { return mealDate; }
    public void setMealDate(LocalDate mealDate) { this.mealDate = mealDate; }
    public LocalTime getMealTime() { return mealTime; }
    public void setMealTime(LocalTime mealTime) { this.mealTime = mealTime; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public List<CreateFoodEntryRequest> getEntries() { return entries; }
    public void setEntries(List<CreateFoodEntryRequest> entries) { this.entries = entries; }
}
