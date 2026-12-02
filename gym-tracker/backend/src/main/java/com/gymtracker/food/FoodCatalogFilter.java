package com.gymtracker.food;

import com.gymtracker.nutrition.FoodSourceType;

public record FoodCatalogFilter(
        String search,
        String category,
        String brand,
        String barcode,
        FoodSourceType source,
        boolean includeCustom
) {
    public static FoodCatalogFilter empty() {
        return new FoodCatalogFilter(null, null, null, null, null, true);
    }
}
