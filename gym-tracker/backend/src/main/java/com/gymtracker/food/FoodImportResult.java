package com.gymtracker.food;

public record FoodImportResult(
        FoodDto food,
        boolean duplicate,
        String message
) {}
