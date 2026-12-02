package com.gymtracker.food;

import com.gymtracker.nutrition.FoodItem;
import com.gymtracker.nutrition.NutritionBasis;
import com.gymtracker.nutrition.ReferenceUnit;

public final class FoodDtoMapper {

    private FoodDtoMapper() {}

    public static FoodDto toDto(FoodItem food) {
        if (food == null) {
            return null;
        }
        NutritionBasis basis = food.getNutritionBasis() != null ? food.getNutritionBasis() : NutritionBasis.UNKNOWN;
        String unit = ReferenceUnit.parse(food.getReferenceUnit()).getDbValue();
        boolean per100g = basis == NutritionBasis.PER_100_G && "g".equals(unit);
        boolean per100ml = basis == NutritionBasis.PER_100_ML && "ml".equals(unit);
        boolean perServing = basis == NutritionBasis.PER_SERVING;

        return new FoodDto(
                food.getId(),
                food.getSlug(),
                food.getName(),
                food.getDescription(),
                food.getBrand(),
                food.getBarcode(),
                food.getCategory(),
                per100g ? food.getKcal() : null,
                per100g ? food.getProteinG() : null,
                per100g ? food.getCarbsG() : null,
                per100g ? food.getFatG() : null,
                per100g ? food.getFiberG() : null,
                per100g ? food.getSugarG() : null,
                per100g ? food.getSatFatG() : null,
                per100g ? food.getSodiumMg() : null,
                per100g ? food.getMagnesiumMg() : null,
                per100g ? food.getPotassiumMg() : null,
                per100ml ? food.getKcal() : null,
                per100ml ? food.getProteinG() : null,
                per100ml ? food.getCarbsG() : null,
                per100ml ? food.getFatG() : null,
                per100ml ? food.getFiberG() : null,
                per100ml ? food.getSugarG() : null,
                per100ml ? food.getSatFatG() : null,
                per100ml ? food.getSodiumMg() : null,
                per100ml ? food.getMagnesiumMg() : null,
                per100ml ? food.getPotassiumMg() : null,
                perServing ? food.getKcal() : null,
                perServing ? food.getProteinG() : null,
                perServing ? food.getCarbsG() : null,
                perServing ? food.getFatG() : null,
                perServing ? food.getFiberG() : null,
                perServing ? food.getSugarG() : null,
                perServing ? food.getSatFatG() : null,
                perServing ? food.getSodiumMg() : null,
                perServing ? food.getMagnesiumMg() : null,
                perServing ? food.getPotassiumMg() : null,
                unit,
                basis,
                food.getSourceType(),
                food.getExternalProvider(),
                food.getExternalId(),
                food.getExternalSourceUrl(),
                food.getServingLabel(),
                "g".equals(unit) ? food.getServingG() : null,
                "ml".equals(unit) ? food.getServingG() : null,
                food.getOwnerUserId(),
                food.getCreatedAt(),
                food.getUpdatedAt(),
                food.getVersion()
        );
    }
}
