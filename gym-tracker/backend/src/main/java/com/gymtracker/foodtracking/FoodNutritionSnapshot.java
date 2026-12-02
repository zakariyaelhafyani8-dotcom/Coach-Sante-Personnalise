package com.gymtracker.foodtracking;

import com.gymtracker.nutrition.NutritionBasis;

import java.math.BigDecimal;

public record FoodNutritionSnapshot(
        Long foodId,
        String slug,
        String name,
        String brand,
        String category,
        NutritionBasis nutritionBasis,
        String referenceUnit,
        BigDecimal servingAmount,
        NutrientSet nutrientsPerReference,
        String sourceType,
        String externalProvider,
        String externalId,
        String externalSourceUrl,
        Long sourceMealItemId
) {}
