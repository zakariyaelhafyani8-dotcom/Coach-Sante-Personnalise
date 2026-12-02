package com.gymtracker.healthdashboard;

import com.gymtracker.foodtracking.DailyNutritionSummaryDto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record HealthNutritionSummaryDto(
        LocalDate start,
        LocalDate end,
        int periodDays,
        List<DailyNutritionSummaryDto> dailySummaries,
        BigDecimal calories,
        BigDecimal dailyTargetCalories,
        BigDecimal targetCaloriesTotal,
        BigDecimal remainingCalories,
        BigDecimal completionPercentage,
        BigDecimal proteinG,
        BigDecimal dailyTargetProteinG,
        BigDecimal carbohydratesG,
        BigDecimal dailyTargetCarbohydrateG,
        BigDecimal fatG,
        BigDecimal dailyTargetFatG,
        BigDecimal fiberG,
        BigDecimal dailyTargetFiberG,
        long mealCount,
        long entryCount,
        int daysWithConsumption,
        int daysWithoutRecordedConsumption,
        BigDecimal averageDailyCaloriesOnRecordedDays,
        BigDecimal averageDailyProteinGOnRecordedDays,
        BigDecimal averageDailyCarbohydratesGOnRecordedDays,
        BigDecimal averageDailyFatGOnRecordedDays,
        BigDecimal averageDailyFiberGOnRecordedDays,
        boolean hasPartialNutritionData,
        boolean dataAvailable,
        boolean targetsAvailable
) {}
