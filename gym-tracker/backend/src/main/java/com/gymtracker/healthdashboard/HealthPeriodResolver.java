package com.gymtracker.healthdashboard;

import com.gymtracker.foodtracking.NutritionCalculationException;
import com.gymtracker.foodtracking.NutritionHistoryPeriod;
import com.gymtracker.foodtracking.NutritionHistoryService;
import com.gymtracker.foodtracking.NutritionTrackingService;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;

@Component
public class HealthPeriodResolver {

    public static final int MAX_PERIOD_DAYS = NutritionHistoryService.MAX_PERIOD_DAYS;

    private final NutritionTrackingService nutritionTrackingService;

    public HealthPeriodResolver(NutritionTrackingService nutritionTrackingService) {
        this.nutritionTrackingService = nutritionTrackingService;
    }

    public HealthPeriod resolve(LocalDate from,
                                 LocalDate to,
                                 NutritionHistoryPeriod period,
                                 String timezone,
                                 LocalDate referenceDate) {
        ZoneId zone = nutritionTrackingService.parseZone(timezone);
        LocalDate end = to != null ? to : referenceDate != null ? referenceDate : LocalDate.now(zone);
        NutritionHistoryPeriod effectivePeriod = period != null ? period : NutritionHistoryPeriod.LAST_30_DAYS;
        LocalDate start = from;
        if (start == null) {
            start = switch (effectivePeriod) {
                case TODAY -> end;
                case LAST_7_DAYS -> end.minusDays(6);
                case LAST_30_DAYS -> end.minusDays(29);
                case LAST_90_DAYS -> end.minusDays(89);
                case CUSTOM -> end.minusDays(29);
            };
        }
        if (start.isAfter(end)) {
            throw new NutritionCalculationException("from must be before or equal to to");
        }
        if (start.plusDays(MAX_PERIOD_DAYS).isBefore(end)) {
            throw new NutritionCalculationException("Health dashboard period is too large");
        }
        return new HealthPeriod(start, end, zone, effectivePeriod.name(), effectivePeriod);
    }

    public record HealthPeriod(
            LocalDate start,
            LocalDate end,
            ZoneId zone,
            String periodName,
            NutritionHistoryPeriod period
    ) {
        public int days() {
            return (int) ChronoUnit.DAYS.between(start, end) + 1;
        }
    }
}
