package com.gymtracker.foodtracking;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.util.List;

public final class MealLogDtoMapper {

    private MealLogDtoMapper() {}

    public static MealLogDto toDto(MealLog mealLog, ObjectMapper objectMapper) {
        List<FoodEntryDto> entries = mealLog.getFoodEntries().stream()
                .map(entry -> FoodEntryDtoMapper.toDto(entry, objectMapper))
                .toList();
        return new MealLogDto(
                mealLog.getId(),
                mealLog.getMealType(),
                mealLog.getMealDate(),
                mealLog.getMealTime(),
                mealLog.getNotes(),
                mealLog.getSourceNutritionPlanId(),
                entries,
                totals(mealLog),
                mealLog.getCreatedAt(),
                mealLog.getUpdatedAt(),
                mealLog.getVersion()
        );
    }

    public static NutritionTotals totals(MealLog mealLog) {
        NutrientSet total = NutrientSet.empty();
        for (FoodEntry entry : mealLog.getFoodEntries()) {
            total = total.add(new NutrientSet(
                    entry.getCalories(),
                    entry.getProteinG(),
                    entry.getCarbohydratesG(),
                    entry.getFatG(),
                    entry.getFiberG(),
                    entry.getSugarG(),
                    entry.getSaturatedFatG(),
                    entry.getSodiumMg()
            ));
        }
        return NutritionTotals.scaled(total);
    }

    public static BigDecimal entryCount(MealLog mealLog) {
        return BigDecimal.valueOf(mealLog.getFoodEntries().size());
    }
}
