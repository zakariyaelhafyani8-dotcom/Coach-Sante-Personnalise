package com.gymtracker.food;

public record MlFoodImportReport(
        int totalCandidates,
        int imported,
        int skippedExisting,
        int invalid,
        int unknownNutritionBasis,
        int page,
        int size,
        int nextOffset,
        boolean dryRun
) {}
