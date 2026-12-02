package com.gymtracker.foodtracking;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.LocalDateTime;
import java.util.List;

public record MealLogDto(
        Long id,
        MealType mealType,
        LocalDate mealDate,
        LocalTime mealTime,
        String notes,
        Long sourceNutritionPlanId,
        List<FoodEntryDto> entries,
        NutritionTotals totals,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        Long version
) {}
