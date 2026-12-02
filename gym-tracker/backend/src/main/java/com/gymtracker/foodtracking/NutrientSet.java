package com.gymtracker.foodtracking;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public record NutrientSet(
        BigDecimal calories,
        BigDecimal proteinG,
        BigDecimal carbohydratesG,
        BigDecimal fatG,
        BigDecimal fiberG,
        BigDecimal sugarG,
        BigDecimal saturatedFatG,
        BigDecimal sodiumMg
) {
    public static NutrientSet empty() {
        return new NutrientSet(null, null, null, null, null, null, null, null);
    }

    public NutrientSet multiply(BigDecimal factor) {
        return new NutrientSet(
                scaleMultiply(calories, factor),
                scaleMultiply(proteinG, factor),
                scaleMultiply(carbohydratesG, factor),
                scaleMultiply(fatG, factor),
                scaleMultiply(fiberG, factor),
                scaleMultiply(sugarG, factor),
                scaleMultiply(saturatedFatG, factor),
                scaleMultiply(sodiumMg, factor)
        );
    }

    public NutrientSet add(NutrientSet other) {
        return new NutrientSet(
                addNullable(calories, other.calories),
                addNullable(proteinG, other.proteinG),
                addNullable(carbohydratesG, other.carbohydratesG),
                addNullable(fatG, other.fatG),
                addNullable(fiberG, other.fiberG),
                addNullable(sugarG, other.sugarG),
                addNullable(saturatedFatG, other.saturatedFatG),
                addNullable(sodiumMg, other.sodiumMg)
        );
    }

    public boolean hasUnknown() {
        return calories == null || proteinG == null || carbohydratesG == null || fatG == null
                || fiberG == null || sugarG == null || saturatedFatG == null || sodiumMg == null;
    }

    public List<BigDecimal> values() {
        List<BigDecimal> result = new ArrayList<>();
        result.add(calories);
        result.add(proteinG);
        result.add(carbohydratesG);
        result.add(fatG);
        result.add(fiberG);
        result.add(sugarG);
        result.add(saturatedFatG);
        result.add(sodiumMg);
        return result;
    }

    private static BigDecimal scaleMultiply(BigDecimal value, BigDecimal factor) {
        if (value == null) return null;
        BigDecimal result = value.multiply(factor).setScale(NutritionCalculationService.ROUNDING_SCALE, NutritionCalculationService.ROUNDING_MODE);
        return result.compareTo(BigDecimal.ZERO) == 0 ? BigDecimal.ZERO : result;
    }

    private static BigDecimal addNullable(BigDecimal left, BigDecimal right) {
        if (left == null && right == null) return null;
        BigDecimal result = left == null ? BigDecimal.ZERO : left;
        if (right != null) result = result.add(right);
        result = result.setScale(NutritionCalculationService.ROUNDING_SCALE, NutritionCalculationService.ROUNDING_MODE);
        return result.compareTo(BigDecimal.ZERO) == 0 ? BigDecimal.ZERO : result;
    }
}
