package com.gymtracker.foodtracking;

import com.gymtracker.model.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

@Service
public class NutritionTrackingService {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private final MealLogRepository mealLogRepository;
    private final FoodEntryRepository foodEntryRepository;
    private final NutritionGoalService nutritionGoalService;

    public NutritionTrackingService(MealLogRepository mealLogRepository,
                                    FoodEntryRepository foodEntryRepository,
                                    NutritionGoalService nutritionGoalService) {
        this.mealLogRepository = mealLogRepository;
        this.foodEntryRepository = foodEntryRepository;
        this.nutritionGoalService = nutritionGoalService;
    }

    @Transactional(readOnly = true)
    public DailyNutritionSummaryDto dailySummary(User user, LocalDate requestedDate, String timezone) {
        ZoneId zone = parseZone(timezone);
        LocalDate date = requestedDate != null ? requestedDate : LocalDate.now(zone);
        List<MealLog> meals = mealLogRepository.findByUserIdAndMealDateOrderByMealTimeAscCreatedAtAsc(user.getId(), date);
        List<FoodEntry> entries = foodEntryRepository.findUserEntriesByMealDate(user.getId(), date);

        NutrientSet total = NutrientSet.empty();
        boolean partial = false;
        for (FoodEntry entry : entries) {
            total = total.add(new NutrientSet(
                    entry.getCalories(),
                    entry.getProteinG(),
                    entry.getCarbohydratesG(),
                    entry.getFatG(),
                    entry.getFiberG(),
                    entry.getSugarG(),
                    entry.getSaturatedFatG(),
                    entry.getSodiumMg()
            ));
            if (unknown(entry)) partial = true;
        }

        NutritionGoalDto goal = nutritionGoalService.getActiveGoal(user, date).orElse(null);
        BigDecimal calories = total.calories();
        BigDecimal targetCalories = goal != null ? goal.dailyCalories() : null;
        BigDecimal protein = total.proteinG();
        BigDecimal carbohydrates = total.carbohydratesG();
        BigDecimal fat = total.fatG();
        BigDecimal fiber = total.fiberG();

        return new DailyNutritionSummaryDto(
                date,
                zone.getId(),
                new CaloriesSummaryDto(
                        calories,
                        targetCalories,
                        difference(targetCalories, calories),
                        percentage(calories, targetCalories)
                ),
                new MacroSummaryDto(protein, goal != null ? goal.proteinGoal() : null),
                new MacroSummaryDto(carbohydrates, goal != null ? goal.carbohydrateGoal() : null),
                new MacroSummaryDto(fat, goal != null ? goal.fatGoal() : null),
                new MacroSummaryDto(fiber, goal != null ? goal.fiberGoal() : null),
                meals.size(),
                entries.size(),
                partial
        );
    }

    public ZoneId parseZone(String timezone) {
        try {
            return timezone == null || timezone.isBlank() ? ZoneId.systemDefault() : ZoneId.of(timezone.trim());
        } catch (RuntimeException ex) {
            throw new NutritionCalculationException("Invalid timezone: " + timezone);
        }
    }

    private boolean unknown(FoodEntry entry) {
        return entry.getCalories() == null || entry.getProteinG() == null || entry.getCarbohydratesG() == null
                || entry.getFatG() == null || entry.getFiberG() == null || entry.getSugarG() == null
                || entry.getSaturatedFatG() == null || entry.getSodiumMg() == null;
    }

    private BigDecimal difference(BigDecimal target, BigDecimal consumed) {
        if (target == null || consumed == null) return null;
        return target.subtract(consumed).setScale(NutritionCalculationService.ROUNDING_SCALE, RoundingMode.HALF_UP);
    }

    private BigDecimal percentage(BigDecimal consumed, BigDecimal target) {
        if (consumed == null || target == null || target.compareTo(BigDecimal.ZERO) <= 0) return null;
        return consumed.multiply(HUNDRED)
                .divide(target, NutritionCalculationService.ROUNDING_SCALE, RoundingMode.HALF_UP);
    }
}
