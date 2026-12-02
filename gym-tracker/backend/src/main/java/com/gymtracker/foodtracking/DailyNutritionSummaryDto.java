package com.gymtracker.foodtracking;

import java.time.LocalDate;

public record DailyNutritionSummaryDto(
        LocalDate date,
        String timezone,
        CaloriesSummaryDto calories,
        MacroSummaryDto proteinG,
        MacroSummaryDto carbohydratesG,
        MacroSummaryDto fatG,
        MacroSummaryDto fiberG,
        Integer mealCount,
        Integer entryCount,
        boolean hasPartialNutritionData
) {}
