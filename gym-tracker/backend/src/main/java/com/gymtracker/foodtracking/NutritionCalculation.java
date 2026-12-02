package com.gymtracker.foodtracking;

import com.gymtracker.nutrition.NutritionBasis;

import java.math.BigDecimal;

public record NutritionCalculation(
        NutrientSet nutrients,
        BigDecimal quantity,
        String unit,
        BigDecimal originalQuantity,
        String originalUnit,
        NutritionBasis nutritionBasis,
        String nutritionSnapshotJson
) {}
