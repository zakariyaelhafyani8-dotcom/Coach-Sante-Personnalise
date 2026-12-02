package com.gymtracker.food;

import com.gymtracker.nutrition.FoodItem;
import com.gymtracker.nutrition.NutritionBasis;

import java.util.Locale;
import java.util.Map;

public final class FoodNutritionNormalizer {

    private FoodNutritionNormalizer() {}

    public static FoodNutrition normalize(Map<String, Object> nutriments, NutritionBasis basis) {
        Map<String, Object> values = nutriments != null ? nutriments : Map.of();
        boolean perServing = basis == NutritionBasis.PER_SERVING;
        String suffix = perServing ? "_serving" : "_100g";

        Double kcal = number(values, "energy-kcal" + suffix, "energy-kcal" + (perServing ? "" : "_100g"), "kcal" + suffix);
        if (kcal == null) {
            Double kj = number(values, "energy-kj" + suffix, "energy_" + (perServing ? "serving" : "100g"), "energy-kj" + (perServing ? "" : "_100g"));
            kcal = kjToKcal(kj);
        }
        Double sodiumMg = number(values, "sodium_mg" + suffix);
        if (sodiumMg == null) {
            Double sodiumG = number(values, "sodium" + suffix);
            sodiumMg = sodiumG != null ? sodiumG * 1000.0 : null;
        }
        if (sodiumMg == null) {
            Double saltG = number(values, "salt" + suffix);
            sodiumMg = saltToSodiumMg(saltG);
        }
        Double magnesiumMg = number(values, "magnesium_mg" + suffix);
        if (magnesiumMg == null) {
            Double magnesiumG = number(values, "magnesium" + suffix);
            magnesiumMg = magnesiumG != null ? magnesiumG * 1000.0 : null;
        }
        Double potassiumMg = number(values, "potassium_mg" + suffix);
        if (potassiumMg == null) {
            Double potassiumG = number(values, "potassium" + suffix);
            potassiumMg = potassiumG != null ? potassiumG * 1000.0 : null;
        }

        return new FoodNutrition(
                kcal,
                number(values, "proteins" + suffix, "protein" + suffix, "protein_g" + suffix, "proteins_g" + suffix),
                number(values, "carbohydrates" + suffix, "carbs" + suffix, "carbohydrates_g" + suffix, "carbs_g" + suffix),
                number(values, "fat" + suffix, "fat_g" + suffix),
                number(values, "fiber" + suffix, "fibers" + suffix, "fiber_g" + suffix, "fibre" + suffix),
                number(values, "sugars" + suffix, "sugar" + suffix, "sugar_g" + suffix, "sugars_g" + suffix),
                number(values, "saturated-fat" + suffix, "saturated_fat" + suffix, "sat_fat_g" + suffix, "saturated-fat_g" + suffix),
                sodiumMg,
                magnesiumMg,
                potassiumMg
        );
    }

    public static Double kjToKcal(Double kj) {
        return kj != null ? sanitizeNonNegative(kj / 4.184) : null;
    }

    public static Double saltToSodiumMg(Double saltG) {
        return saltG != null ? sanitizeNonNegative(saltG / 2.5 * 1000.0) : null;
    }

    public static void apply(FoodItem target, FoodNutrition nutrition) {
        if (nutrition == null) {
            return;
        }
        target.setKcal(nutrition.kcal());
        target.setProteinG(nutrition.proteinG());
        target.setCarbsG(nutrition.carbohydratesG());
        target.setFatG(nutrition.fatG());
        target.setFiberG(nutrition.fiberG());
        target.setSugarG(nutrition.sugarG());
        target.setSatFatG(nutrition.saturatedFatG());
        target.setSodiumMg(nutrition.sodiumMg());
        target.setMagnesiumMg(nutrition.magnesiumMg());
        target.setPotassiumMg(nutrition.potassiumMg());
    }

    public static Double sanitizeNonNegative(Double value) {
        if (value == null || !Double.isFinite(value) || value < 0) {
            return null;
        }
        return value;
    }

    private static Double number(Map<String, Object> values, String... keys) {
        for (String key : keys) {
            Object value = values.get(key);
            Double parsed = parseNumber(value);
            if (parsed != null) {
                return parsed;
            }
            Object lower = values.get(key.toLowerCase(Locale.ROOT));
            parsed = parseNumber(lower);
            if (parsed != null) {
                return parsed;
            }
        }
        return null;
    }

    private static Double parseNumber(Object value) {
        if (value == null) {
            return null;
        }
        try {
            Double parsed = value instanceof Number number
                    ? number.doubleValue()
                    : Double.parseDouble(String.valueOf(value).trim().replace(",", "."));
            return sanitizeNonNegative(parsed);
        } catch (NumberFormatException ex) {
            return null;
        }
    }
}
