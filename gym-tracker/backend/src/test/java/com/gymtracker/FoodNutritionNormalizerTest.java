package com.gymtracker;

import com.gymtracker.nutrition.NutritionBasis;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class FoodNutritionNormalizerTest {

    @Test
    void normalizesKnownOpenFoodFactsNutrientsAndUnknownFields() {
        var nutrition = com.gymtracker.food.FoodNutritionNormalizer.normalize(Map.of(
                "energy-kcal_100g", "247",
                "proteins_100g", "31",
                "carbohydrates_100g", "0",
                "fat_100g", "3.6",
                "fiber_100g", "0",
                "sugars_100g", "0",
                "saturated-fat_100g", "0",
                "sodium_100g", "0.06",
                "salt_100g", "0.15"
        ), NutritionBasis.PER_100_G);

        assertEquals(247.0, nutrition.kcal());
        assertEquals(31.0, nutrition.proteinG());
        assertEquals(0.0, nutrition.carbohydratesG());
        assertEquals(3.6, nutrition.fatG());
        assertEquals(0.0, nutrition.fiberG());
        assertEquals(60.0, nutrition.sodiumMg());
        assertNull(nutrition.magnesiumMg());
        assertNull(nutrition.potassiumMg());
    }

    @Test
    void convertsClearlyIdentifiedKjAndSaltWithoutInventingUnknownValues() {
        var nutrition = com.gymtracker.food.FoodNutritionNormalizer.normalize(Map.of(
                "energy-kj_100g", "418.4",
                "salt_100g", "1.0"
        ), NutritionBasis.PER_100_G);

        assertEquals(100.0, nutrition.kcal(), 0.001);
        assertEquals(400.0, nutrition.sodiumMg(), 0.001);
        assertNull(nutrition.proteinG());
        assertNull(nutrition.fatG());
        assertNull(nutrition.carbohydratesG());
    }

    @Test
    void unknownAndNegativeNutritionStaysNullNotZero() {
        var nutrition = com.gymtracker.food.FoodNutritionNormalizer.normalize(Map.of(
                "proteins_100g", "-3",
                "fat_100g", "not-a-number"
        ), NutritionBasis.UNKNOWN);

        assertNull(nutrition.proteinG());
        assertNull(nutrition.fatG());
        assertNull(nutrition.kcal());
        assertNull(nutrition.fiberG());
    }

    @Test
    void doesNotTreatPerServingOrMlAsPer100g() {
        var nutrition = com.gymtracker.food.FoodNutritionNormalizer.normalize(Map.of(
                "energy-kcal_serving", "120"
        ), NutritionBasis.PER_SERVING);

        assertEquals(120.0, nutrition.kcal());
        assertEquals(com.gymtracker.food.FoodNutritionNormalizer.sanitizeNonNegative(1.0), 1.0);
        assertNull(com.gymtracker.food.FoodNutritionNormalizer.sanitizeNonNegative(-1.0));
    }
}
