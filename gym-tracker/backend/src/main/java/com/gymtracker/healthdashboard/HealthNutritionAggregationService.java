package com.gymtracker.healthdashboard;

import com.gymtracker.foodtracking.DailyNutritionSummaryDto;
import com.gymtracker.foodtracking.FoodEntry;
import com.gymtracker.foodtracking.MealLog;
import com.gymtracker.foodtracking.MealLogRepository;
import com.gymtracker.foodtracking.NutritionCalculationService;
import com.gymtracker.foodtracking.NutritionGoalDto;
import com.gymtracker.foodtracking.NutritionGoalService;
import com.gymtracker.foodtracking.NutritionTotals;
import com.gymtracker.foodtracking.NutrientSet;
import com.gymtracker.model.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class HealthNutritionAggregationService {

    private final MealLogRepository mealLogRepository;
    private final NutritionGoalService nutritionGoalService;

    public HealthNutritionAggregationService(MealLogRepository mealLogRepository,
                                             NutritionGoalService nutritionGoalService) {
        this.mealLogRepository = mealLogRepository;
        this.nutritionGoalService = nutritionGoalService;
    }

    @Transactional(readOnly = true)
    public HealthNutritionSummaryDto aggregate(User user, HealthPeriodResolver.HealthPeriod period, String timezone) {
        List<MealLog> logs = mealLogRepository.findByUserIdAndMealDateBetweenOrderByMealDateAscMealTimeAscCreatedAtAsc(
                user.getId(), period.start(), period.end());
        List<DailyNutritionSummaryDto> dailySummaries = new ArrayList<>();
        NutrientSet total = NutrientSet.empty();
        long mealCount = 0;
        long entryCount = 0;
        int daysWithConsumption = 0;
        boolean partial = false;
        BigDecimal targetTotal = BigDecimal.ZERO;
        boolean targetTotalAvailable = true;
        boolean anyTarget = false;
        BigDecimal lastDailyTargetCalories = null;
        BigDecimal lastDailyTargetProteinG = null;
        BigDecimal lastDailyTargetCarbohydrateG = null;
        BigDecimal lastDailyTargetFatG = null;
        BigDecimal lastDailyTargetFiberG = null;

        Map<LocalDate, List<MealLog>> dailyLogs = new LinkedHashMap<>();
        for (MealLog log : logs) dailyLogs.computeIfAbsent(log.getMealDate(), key -> new ArrayList<>()).add(log);

        for (LocalDate date = period.start(); !date.isAfter(period.end()); date = date.plusDays(1)) {
            List<MealLog> dayLogs = dailyLogs.getOrDefault(date, List.of());
            NutritionGoalDto goal = nutritionGoalService.getActiveGoal(user, date).orElse(null);
            NutrientSet dayTotal = NutrientSet.empty();
            boolean dayPartial = false;
            long dayEntries = 0;
            if (goal != null) {
                anyTarget = true;
                lastDailyTargetCalories = goal.dailyCalories();
                lastDailyTargetProteinG = goal.proteinGoal();
                lastDailyTargetCarbohydrateG = goal.carbohydrateGoal();
                lastDailyTargetFatG = goal.fatGoal();
                lastDailyTargetFiberG = goal.fiberGoal();
                if (goal.dailyCalories() == null) targetTotalAvailable = false;
                else targetTotal = targetTotal.add(goal.dailyCalories());
            } else {
                targetTotalAvailable = false;
            }
            for (MealLog log : dayLogs) {
                mealCount++;
                for (FoodEntry entry : log.getFoodEntries()) {
                    entryCount++;
                    dayEntries++;
                    NutrientSet nutrients = nutrients(entry);
                    dayTotal = dayTotal.add(nutrients);
                    total = total.add(nutrients);
                    if (unknown(entry)) { dayPartial = true; partial = true; }
                }
            }
            NutritionTotals dayTotals = dayEntries == 0 ? null : NutritionTotals.scaled(dayTotal);
            if (dayEntries > 0) daysWithConsumption++;
            BigDecimal dayTargetCalories = goal == null ? null : goal.dailyCalories();
            dailySummaries.add(new DailyNutritionSummaryDto(
                    date, period.zone().getId(),
                    new com.gymtracker.foodtracking.CaloriesSummaryDto(dayTotals == null ? null : dayTotals.calories(), dayTargetCalories,
                            dayTotals == null || dayTargetCalories == null ? null : scale(dayTargetCalories.subtract(dayTotals.calories())),
                            dayTotals == null || dayTargetCalories == null || dayTargetCalories.compareTo(BigDecimal.ZERO) <= 0 ? null
                                    : scale(dayTotals.calories().multiply(BigDecimal.valueOf(100)).divide(dayTargetCalories, NutritionCalculationService.ROUNDING_SCALE, RoundingMode.HALF_UP))),
                    new com.gymtracker.foodtracking.MacroSummaryDto(dayTotals == null ? null : dayTotals.proteinG(), goal == null ? null : goal.proteinGoal()),
                    new com.gymtracker.foodtracking.MacroSummaryDto(dayTotals == null ? null : dayTotals.carbohydratesG(), goal == null ? null : goal.carbohydrateGoal()),
                    new com.gymtracker.foodtracking.MacroSummaryDto(dayTotals == null ? null : dayTotals.fatG(), goal == null ? null : goal.fatGoal()),
                    new com.gymtracker.foodtracking.MacroSummaryDto(dayTotals == null ? null : dayTotals.fiberG(), goal == null ? null : goal.fiberGoal()),
                    dayLogs.size(), (int) dayEntries, dayPartial
            ));
        }

        NutritionTotals totals = NutritionTotals.scaled(total);
        boolean hasConsumption = daysWithConsumption > 0;
        BigDecimal calories = totals.calories();
        BigDecimal protein = totals.proteinG();
        BigDecimal carbohydrates = totals.carbohydratesG();
        BigDecimal fat = totals.fatG();
        BigDecimal fiber = totals.fiberG();
        BigDecimal targetCaloriesTotal = anyTarget && targetTotalAvailable ? scale(targetTotal) : null;
        BigDecimal remaining = targetCaloriesTotal == null ? null : scale(targetCaloriesTotal.subtract(calories));
        BigDecimal completion = targetCaloriesTotal == null || targetCaloriesTotal.compareTo(BigDecimal.ZERO) <= 0
                ? null : calories.multiply(BigDecimal.valueOf(100)).divide(targetCaloriesTotal, NutritionCalculationService.ROUNDING_SCALE, RoundingMode.HALF_UP);

        return new HealthNutritionSummaryDto(
                period.start(), period.end(), period.days(), dailySummaries,
                calories, lastDailyTargetCalories, targetCaloriesTotal, remaining, completion,
                protein, lastDailyTargetProteinG, carbohydrates, lastDailyTargetCarbohydrateG,
                fat, lastDailyTargetFatG, fiber, lastDailyTargetFiberG,
                mealCount, entryCount, daysWithConsumption, period.days() - daysWithConsumption,
                hasConsumption ? average(calories, daysWithConsumption) : null,
                hasConsumption ? average(protein, daysWithConsumption) : null,
                hasConsumption ? average(carbohydrates, daysWithConsumption) : null,
                hasConsumption ? average(fat, daysWithConsumption) : null,
                hasConsumption ? average(fiber, daysWithConsumption) : null,
                partial, hasConsumption, anyTarget
        );
    }

    private NutrientSet nutrients(FoodEntry entry) {
        return new NutrientSet(entry.getCalories(), entry.getProteinG(), entry.getCarbohydratesG(), entry.getFatG(),
                entry.getFiberG(), entry.getSugarG(), entry.getSaturatedFatG(), entry.getSodiumMg());
    }

    private boolean unknown(FoodEntry entry) {
        return entry.getCalories() == null || entry.getProteinG() == null || entry.getCarbohydratesG() == null
                || entry.getFatG() == null || entry.getFiberG() == null || entry.getSugarG() == null
                || entry.getSaturatedFatG() == null || entry.getSodiumMg() == null;
    }

    private BigDecimal average(BigDecimal value, int days) {
        if (value == null || days <= 0) return null;
        return value.divide(BigDecimal.valueOf(days), NutritionCalculationService.ROUNDING_SCALE, RoundingMode.HALF_UP);
    }

    private BigDecimal scale(BigDecimal value) {
        return value.setScale(NutritionCalculationService.ROUNDING_SCALE, RoundingMode.HALF_UP);
    }
}
