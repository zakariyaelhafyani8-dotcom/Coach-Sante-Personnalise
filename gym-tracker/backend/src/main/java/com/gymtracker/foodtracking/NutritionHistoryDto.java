package com.gymtracker.foodtracking;

import java.math.BigDecimal;
import java.time.LocalDate;

public record NutritionHistoryDto(
        LocalDate date,
        Integer mealCount,
        Integer entryCount,
        BigDecimal calories,
        BigDecimal proteinG,
        BigDecimal carbohydratesG,
        BigDecimal fatG,
        BigDecimal fiberG,
        boolean hasPartialNutritionData
) {}
