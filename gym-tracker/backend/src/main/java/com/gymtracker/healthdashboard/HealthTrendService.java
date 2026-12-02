package com.gymtracker.healthdashboard;

import com.gymtracker.model.User;
import com.gymtracker.model.WorkoutSession;
import com.gymtracker.repository.WorkoutSessionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
public class HealthTrendService {

    private static final Set<String> SUPPORTED = Set.of("CALORIES", "PROTEIN", "CARBOHYDRATES", "FAT", "FIBER", "WORKOUTS", "DURATION", "WEIGHT", "BODY_FAT_PCT", "WAIST_CM", "CHEST_CM", "ARM_CM");
    private static final List<String> DEFAULT_METRICS = List.of("CALORIES", "PROTEIN", "CARBOHYDRATES", "FAT", "FIBER", "WORKOUTS", "DURATION", "WEIGHT");

    private final HealthNutritionAggregationService nutritionService;
    private final HealthWorkoutAggregationService workoutService;
    private final HealthBodyProgressService bodyService;
    private final WorkoutSessionRepository workoutSessionRepository;

    public HealthTrendService(HealthNutritionAggregationService nutritionService,
                              HealthWorkoutAggregationService workoutService,
                              HealthBodyProgressService bodyService,
                              WorkoutSessionRepository workoutSessionRepository) {
        this.nutritionService = nutritionService;
        this.workoutService = workoutService;
        this.bodyService = bodyService;
        this.workoutSessionRepository = workoutSessionRepository;
    }

    @Transactional(readOnly = true)
    public HealthTrendsResponseDto trends(User user, HealthPeriodResolver.HealthPeriod period, List<String> requestedMetrics, String timezone) {
        List<String> metrics = requestedMetrics == null || requestedMetrics.isEmpty() ? DEFAULT_METRICS : requestedMetrics.stream()
                .map(metric -> metric == null ? "" : metric.toUpperCase(Locale.ROOT).replace('-', '_'))
                .map(metric -> switch (metric) { case "PROTEINS" -> "PROTEIN"; case "CARBS", "CARBOHYDRATE" -> "CARBOHYDRATES"; case "LIPIDS" -> "FAT"; case "WORKOUT" -> "WORKOUTS"; case "WORKOUT_DURATION", "DURATION_MINUTES" -> "DURATION"; default -> metric; })
                .toList();
        for (String metric : metrics) if (!SUPPORTED.contains(metric)) throw new IllegalArgumentException("Unsupported health trend metric: " + metric);
        HealthNutritionSummaryDto nutrition = nutritionService.aggregate(user, period, timezone);
        HealthWorkoutSummaryDto workouts = workoutService.aggregate(user, period);
        HealthBodyProgressDto body = bodyService.aggregate(user, period);
        List<WorkoutSession> sessions = workoutSessionRepository.findByUserIdAndSessionDateBetweenOrderBySessionDateAsc(user.getId(), period.start(), period.end());
        Map<LocalDate, Long> workoutCounts = new LinkedHashMap<>();
        Map<LocalDate, BigDecimal> durations = new LinkedHashMap<>();
        Map<LocalDate, Boolean> durationKnown = new LinkedHashMap<>();
        for (WorkoutSession session : sessions) {
            workoutCounts.merge(session.getSessionDate(), 1L, Long::sum);
            if (session.getDurationMinutes() != null) {
                durations.merge(session.getSessionDate(), BigDecimal.valueOf(session.getDurationMinutes()), BigDecimal::add);
                durationKnown.put(session.getSessionDate(), true);
            }
        }
        List<HealthTrendDto> trends = metrics.stream().map(metric -> toTrend(metric, period, nutrition, workouts, body, workoutCounts, durations, durationKnown)).toList();
        return new HealthTrendsResponseDto(periodDto(period), trends, trends.stream().anyMatch(HealthTrendDto::dataAvailable));
    }

    private HealthTrendDto toTrend(String metric, HealthPeriodResolver.HealthPeriod period, HealthNutritionSummaryDto nutrition,
                                   HealthWorkoutSummaryDto workouts, HealthBodyProgressDto body, Map<LocalDate, Long> workoutCounts,
                                   Map<LocalDate, BigDecimal> durations, Map<LocalDate, Boolean> durationKnown) {
        Map<LocalDate, BigDecimal> values = new LinkedHashMap<>();
        Map<LocalDate, Boolean> partial = new LinkedHashMap<>();
        String unit;
        String source;
        switch (metric) {
            case "CALORIES" -> { unit = "kcal"; source = "food_entries"; nutrition.dailySummaries().forEach(day -> { values.put(day.date(), day.calories().consumed()); partial.put(day.date(), day.hasPartialNutritionData()); }); }
            case "PROTEIN" -> { unit = "g"; source = "food_entries"; nutrition.dailySummaries().forEach(day -> { values.put(day.date(), day.proteinG().consumed()); partial.put(day.date(), day.hasPartialNutritionData()); }); }
            case "CARBOHYDRATES" -> { unit = "g"; source = "food_entries"; nutrition.dailySummaries().forEach(day -> { values.put(day.date(), day.carbohydratesG().consumed()); partial.put(day.date(), day.hasPartialNutritionData()); }); }
            case "FAT" -> { unit = "g"; source = "food_entries"; nutrition.dailySummaries().forEach(day -> { values.put(day.date(), day.fatG().consumed()); partial.put(day.date(), day.hasPartialNutritionData()); }); }
            case "FIBER" -> { unit = "g"; source = "food_entries"; nutrition.dailySummaries().forEach(day -> { values.put(day.date(), day.fiberG().consumed()); partial.put(day.date(), day.hasPartialNutritionData()); }); }
            case "WORKOUTS" -> { unit = "sessions"; source = "workout_sessions"; workoutCounts.forEach((date, count) -> values.put(date, BigDecimal.valueOf(count))); }
            case "DURATION" -> { unit = "minutes"; source = "workout_sessions.duration_minutes"; durations.forEach(values::put); }
            default -> { unit = metricUnit(metric); source = "progress_records"; body.history().stream().filter(point -> metric.equals(point.metric())).forEach(point -> values.put(point.date(), point.value())); }
        }
        boolean nutritionMetric = Set.of("CALORIES", "PROTEIN", "CARBOHYDRATES", "FAT", "FIBER").contains(metric);
        List<HealthTrendPointDto> points = new ArrayList<>();
        boolean anyPartial = false;
        LocalDate date = period.start();
        while (!date.isAfter(period.end())) {
            BigDecimal value = values.get(date);
            boolean available = value != null && (!metric.equals("DURATION") || durationKnown.getOrDefault(date, false));
            boolean isPartial = partial.getOrDefault(date, false);
            anyPartial |= isPartial;
            points.add(new HealthTrendPointDto(date, available ? value : null, unit, available, isPartial, source));
            date = date.plusDays(1);
        }
        List<BigDecimal> known = points.stream().filter(HealthTrendPointDto::dataAvailable).map(HealthTrendPointDto::value).toList();
        BigDecimal first = known.isEmpty() ? null : known.get(0);
        BigDecimal last = known.isEmpty() ? null : known.get(known.size() - 1);
        BigDecimal change = first == null || last == null ? null : scale(last.subtract(first));
        BigDecimal changePercentage = first == null || first.compareTo(BigDecimal.ZERO) == 0 ? null : scale(change.divide(first, 6, RoundingMode.HALF_UP).multiply(BigDecimal.valueOf(100)));
        return new HealthTrendDto(metric, unit, periodDto(period), points, !known.isEmpty(), anyPartial, first, last, change, changePercentage,
                known.size() < 2 ? null : change.compareTo(BigDecimal.ZERO) > 0 ? "UP" : change.compareTo(BigDecimal.ZERO) < 0 ? "DOWN" : "STABLE");
    }

    private String metricUnit(String metric) { return switch (metric) { case "WEIGHT" -> "kg"; case "BODY_FAT_PCT" -> "%"; default -> "cm"; }; }
    private BigDecimal scale(BigDecimal value) { return value.setScale(6, RoundingMode.HALF_UP); }
    private HealthPeriodDto periodDto(HealthPeriodResolver.HealthPeriod period) { return new HealthPeriodDto(period.end(), period.start(), period.end(), period.zone().getId(), period.periodName(), period.days()); }
}
