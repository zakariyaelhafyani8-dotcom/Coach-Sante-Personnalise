package com.gymtracker.foodtracking;

import com.gymtracker.model.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class NutritionHistoryService {

    public static final int MAX_PERIOD_DAYS = 366;
    public static final int MAX_PAGE_SIZE = 100;

    private final MealLogRepository mealLogRepository;
    private final NutritionTrackingService nutritionTrackingService;

    public NutritionHistoryService(MealLogRepository mealLogRepository,
                                   NutritionTrackingService nutritionTrackingService) {
        this.mealLogRepository = mealLogRepository;
        this.nutritionTrackingService = nutritionTrackingService;
    }

    @Transactional(readOnly = true)
    public Page<NutritionHistoryDto> getHistory(User user,
                                                LocalDate from,
                                                LocalDate to,
                                                NutritionHistoryPeriod period,
                                                String timezone,
                                                Pageable pageable) {
        ZoneId zone = nutritionTrackingService.parseZone(timezone);
        LocalDate end = to != null ? to : LocalDate.now(zone);
        LocalDate start = from;
        NutritionHistoryPeriod effectivePeriod = period != null ? period : NutritionHistoryPeriod.CUSTOM;
        if (start == null) {
            start = switch (effectivePeriod) {
                case TODAY -> end;
                case LAST_7_DAYS -> end.minusDays(6);
                case LAST_30_DAYS -> end.minusDays(29);
                case LAST_90_DAYS -> end.minusDays(89);
                case CUSTOM -> end.minusDays(29);
            };
        }
        if (start.isAfter(end)) throw new NutritionCalculationException("from must be before or equal to to");
        if (start.plusDays(MAX_PERIOD_DAYS).isBefore(end)) throw new NutritionCalculationException("History period is too large");

        List<MealLog> logs = mealLogRepository.findByUserIdAndMealDateBetweenOrderByMealDateAscMealTimeAscCreatedAtAsc(
                user.getId(), start, end);
        Map<LocalDate, List<MealLog>> byDay = new LinkedHashMap<>();
        for (MealLog log : logs) {
            byDay.computeIfAbsent(log.getMealDate(), key -> new ArrayList<>()).add(log);
        }

        List<NutritionHistoryDto> allDays = new ArrayList<>();
        for (Map.Entry<LocalDate, List<MealLog>> day : byDay.entrySet()) {
            allDays.add(toDay(day.getKey(), day.getValue()));
        }
        allDays.sort(Comparator.comparing(NutritionHistoryDto::date).reversed());

        int safePage = Math.max(0, pageable.getPageNumber());
        int safeSize = Math.min(MAX_PAGE_SIZE, Math.max(1, pageable.getPageSize()));
        int fromIndex = Math.min(safePage * safeSize, allDays.size());
        int toIndex = Math.min(fromIndex + safeSize, allDays.size());
        return new PageImpl<>(
                allDays.subList(fromIndex, toIndex),
                PageRequest.of(safePage, safeSize),
                allDays.size()
        );
    }

    private NutritionHistoryDto toDay(LocalDate date, List<MealLog> meals) {
        NutrientSet total = NutrientSet.empty();
        int entries = 0;
        boolean partial = false;
        for (MealLog meal : meals) {
            for (FoodEntry entry : meal.getFoodEntries()) {
                entries++;
                total = total.add(new NutrientSet(
                        entry.getCalories(), entry.getProteinG(), entry.getCarbohydratesG(), entry.getFatG(),
                        entry.getFiberG(), entry.getSugarG(), entry.getSaturatedFatG(), entry.getSodiumMg()
                ));
                if (unknown(entry)) partial = true;
            }
        }
        NutritionTotals totals = NutritionTotals.scaled(total);
        return new NutritionHistoryDto(
                date,
                meals.size(),
                entries,
                totals.calories(),
                totals.proteinG(),
                totals.carbohydratesG(),
                totals.fatG(),
                totals.fiberG(),
                partial
        );
    }

    private boolean unknown(FoodEntry entry) {
        return entry.getCalories() == null || entry.getProteinG() == null || entry.getCarbohydratesG() == null
                || entry.getFatG() == null || entry.getFiberG() == null || entry.getSugarG() == null
                || entry.getSaturatedFatG() == null || entry.getSodiumMg() == null;
    }
}
