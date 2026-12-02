package com.gymtracker.foodtracking;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

public final class FoodEntryDtoMapper {

    private FoodEntryDtoMapper() {}

    public static FoodEntryDto toDto(FoodEntry entry, ObjectMapper objectMapper) {
        return new FoodEntryDto(
                entry.getId(),
                entry.getMealLog() != null ? entry.getMealLog().getId() : null,
                entry.getFoodItem() != null ? entry.getFoodItem().getId() : null,
                entry.getFoodNameSnapshot(),
                entry.getQuantity(),
                entry.getUnit(),
                entry.getOriginalQuantity(),
                entry.getOriginalUnit(),
                entry.getNutritionBasis(),
                entry.getCalories(),
                entry.getProteinG(),
                entry.getCarbohydratesG(),
                entry.getFatG(),
                entry.getFiberG(),
                entry.getSugarG(),
                entry.getSaturatedFatG(),
                entry.getSodiumMg(),
                snapshot(entry.getNutritionSnapshot(), objectMapper),
                entry.getSourceMealItemId(),
                entry.getCreatedAt(),
                entry.getUpdatedAt(),
                entry.getVersion()
        );
    }

    private static JsonNode snapshot(String json, ObjectMapper objectMapper) {
        try {
            return objectMapper.readTree(json);
        } catch (Exception ex) {
            throw new NutritionCalculationException("Nutrition snapshot is invalid");
        }
    }
}
