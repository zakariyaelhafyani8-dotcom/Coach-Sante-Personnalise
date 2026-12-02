package com.gymtracker.foodtracking;

import java.math.BigDecimal;
import java.time.LocalDate;

public record NutritionGoalDto(
        Long id,
        BigDecimal dailyCalories,
        BigDecimal proteinGoal,
        BigDecimal carbohydrateGoal,
        BigDecimal fatGoal,
        BigDecimal fiberGoal,
        LocalDate effectiveFrom,
        Boolean active,
        Long version
) {}
