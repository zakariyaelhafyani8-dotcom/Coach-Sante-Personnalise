package com.gymtracker.food;

public record FoodNutrition(
        Double kcal,
        Double proteinG,
        Double carbohydratesG,
        Double fatG,
        Double fiberG,
        Double sugarG,
        Double saturatedFatG,
        Double sodiumMg,
        Double magnesiumMg,
        Double potassiumMg
) {
    public static FoodNutrition empty() {
        return new FoodNutrition(null, null, null, null, null, null, null, null, null, null);
    }
}
