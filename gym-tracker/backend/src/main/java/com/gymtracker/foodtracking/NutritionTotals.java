package com.gymtracker.foodtracking;

import java.math.BigDecimal;
import java.math.RoundingMode;

public record NutritionTotals(
        BigDecimal calories,
        BigDecimal proteinG,
        BigDecimal carbohydratesG,
        BigDecimal fatG,
        BigDecimal fiberG,
        BigDecimal sugarG,
        BigDecimal saturatedFatG,
        BigDecimal sodiumMg
) {
    public static NutritionTotals empty() {
        return new NutritionTotals(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
    }

    public static NutritionTotals scaled(NutrientSet values) {
        return new NutritionTotals(
                scale(values.calories()), scale(values.proteinG()), scale(values.carbohydratesG()), scale(values.fatG()),
                scale(values.fiberG()), scale(values.sugarG()), scale(values.saturatedFatG()), scale(values.sodiumMg())
        );
    }

    private static BigDecimal scale(BigDecimal value) {
        return value != null ? value.setScale(NutritionCalculationService.ROUNDING_SCALE, RoundingMode.HALF_UP) : null;
    }
}
