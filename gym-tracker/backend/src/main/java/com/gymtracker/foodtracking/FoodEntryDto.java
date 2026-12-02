package com.gymtracker.foodtracking;

import com.fasterxml.jackson.databind.JsonNode;
import com.gymtracker.nutrition.NutritionBasis;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record FoodEntryDto(
        Long id,
        Long mealLogId,
        Long foodId,
        String foodName,
        BigDecimal quantity,
        String unit,
        BigDecimal originalQuantity,
        String originalUnit,
        NutritionBasis nutritionBasis,
        BigDecimal calories,
        BigDecimal proteinG,
        BigDecimal carbohydratesG,
        BigDecimal fatG,
        BigDecimal fiberG,
        BigDecimal sugarG,
        BigDecimal saturatedFatG,
        BigDecimal sodiumMg,
        JsonNode nutritionSnapshot,
        Long sourceMealItemId,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        Long version
) {}
