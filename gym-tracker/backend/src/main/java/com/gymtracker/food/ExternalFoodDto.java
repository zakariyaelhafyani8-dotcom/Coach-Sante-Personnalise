package com.gymtracker.food;

import com.gymtracker.nutrition.NutritionBasis;

import java.util.List;

public record ExternalFoodDto(
        String externalProvider,
        String externalId,
        String name,
        String description,
        String brand,
        String barcode,
        String category,
        NutritionBasis nutritionBasis,
        String referenceUnit,
        FoodNutrition nutrition,
        String servingLabel,
        Double servingGrams,
        String externalSourceUrl,
        List<String> missingFields,
        boolean alreadyImported
) {
    public ExternalFoodDto withAlreadyImported(boolean alreadyImported) {
        return new ExternalFoodDto(externalProvider, externalId, name, description, brand, barcode, category,
                nutritionBasis, referenceUnit, nutrition, servingLabel, servingGrams, externalSourceUrl,
                missingFields, alreadyImported);
    }
}
