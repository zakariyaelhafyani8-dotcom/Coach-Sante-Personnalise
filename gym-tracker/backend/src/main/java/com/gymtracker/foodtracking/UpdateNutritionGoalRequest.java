package com.gymtracker.foodtracking;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;

import java.math.BigDecimal;
import java.time.LocalDate;

public class UpdateNutritionGoalRequest {

    @DecimalMin(value = "0", message = "Daily calories cannot be negative")
    @DecimalMax(value = "999999999.999999", message = "Daily calories are too high")
    private BigDecimal dailyCalories;

    @DecimalMin(value = "0", message = "Protein goal cannot be negative")
    @DecimalMax(value = "999999999.999999", message = "Protein goal is too high")
    private BigDecimal proteinGoal;

    @DecimalMin(value = "0", message = "Carbohydrate goal cannot be negative")
    @DecimalMax(value = "999999999.999999", message = "Carbohydrate goal is too high")
    private BigDecimal carbohydrateGoal;

    @DecimalMin(value = "0", message = "Fat goal cannot be negative")
    @DecimalMax(value = "999999999.999999", message = "Fat goal is too high")
    private BigDecimal fatGoal;

    @DecimalMin(value = "0", message = "Fiber goal cannot be negative")
    @DecimalMax(value = "999999999.999999", message = "Fiber goal is too high")
    private BigDecimal fiberGoal;

    private LocalDate effectiveFrom;

    public BigDecimal getDailyCalories() { return dailyCalories; }
    public void setDailyCalories(BigDecimal dailyCalories) { this.dailyCalories = dailyCalories; }
    public BigDecimal getProteinGoal() { return proteinGoal; }
    public void setProteinGoal(BigDecimal proteinGoal) { this.proteinGoal = proteinGoal; }
    public BigDecimal getCarbohydrateGoal() { return carbohydrateGoal; }
    public void setCarbohydrateGoal(BigDecimal carbohydrateGoal) { this.carbohydrateGoal = carbohydrateGoal; }
    public BigDecimal getFatGoal() { return fatGoal; }
    public void setFatGoal(BigDecimal fatGoal) { this.fatGoal = fatGoal; }
    public BigDecimal getFiberGoal() { return fiberGoal; }
    public void setFiberGoal(BigDecimal fiberGoal) { this.fiberGoal = fiberGoal; }
    public LocalDate getEffectiveFrom() { return effectiveFrom; }
    public void setEffectiveFrom(LocalDate effectiveFrom) { this.effectiveFrom = effectiveFrom; }
}
