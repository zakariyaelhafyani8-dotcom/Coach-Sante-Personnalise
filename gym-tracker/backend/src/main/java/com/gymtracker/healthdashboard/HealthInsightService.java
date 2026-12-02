package com.gymtracker.healthdashboard;

import com.gymtracker.model.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

@Service
public class HealthInsightService {

    private final HealthNutritionAggregationService nutritionService;
    private final HealthWorkoutAggregationService workoutService;
    private final HealthBodyProgressService bodyService;
    private final HealthAdherenceService adherenceService;

    public HealthInsightService(HealthNutritionAggregationService nutritionService,
                                HealthWorkoutAggregationService workoutService,
                                HealthBodyProgressService bodyService,
                                HealthAdherenceService adherenceService) {
        this.nutritionService = nutritionService;
        this.workoutService = workoutService;
        this.bodyService = bodyService;
        this.adherenceService = adherenceService;
    }

    @Transactional(readOnly = true)
    public HealthInsightsResponseDto insights(User user, HealthPeriodResolver.HealthPeriod period, String timezone) {
        HealthNutritionSummaryDto nutrition = nutritionService.aggregate(user, period, timezone);
        HealthWorkoutSummaryDto workouts = workoutService.aggregate(user, period);
        HealthBodyProgressDto body = bodyService.aggregate(user, period);
        HealthAdherenceDto adherence = adherenceService.aggregate(user, period);
        HealthPeriodDto periodDto = new HealthPeriodDto(period.end(), period.start(), period.end(), period.zone().getId(), period.periodName(), period.days());
        List<HealthInsightDto> insights = new ArrayList<>();

        insights.add(new HealthInsightDto("AVERAGE_DAILY_CALORIES", "Average daily calories", "Average over days with recorded consumption, not days without data.",
                nutrition.averageDailyCaloriesOnRecordedDays(), "kcal", periodDto, null, nutrition.dataAvailable(), "Total / days with consumption; absence is not zero"));
        insights.add(new HealthInsightDto("AVERAGE_DAILY_PROTEIN", "Average daily protein", "Average over days with recorded consumption.",
                nutrition.averageDailyProteinGOnRecordedDays(), "g", periodDto, null, nutrition.dataAvailable(), "Total / days with consumption; no invented values"));
        insights.add(new HealthInsightDto("WORKOUT_FREQUENCY", "Sport frequency", "Sessions over period; no recording is not proof of no activity.",
                workouts.averageSessionsPerWeek(), "sessions/week", periodDto, null, workouts.dataAvailable(), "Total sessions / weeks; no invented target"));
        insights.add(new HealthInsightDto("MEAL_REGULARITY", "Meal regularity", "Days with recorded foods / days in period; no recording is not no activity.",
                adherence.nutritionRegularity(), "%", periodDto, null, adherence.nutritionDataAvailable(), "Days with foods / period; no medical claim"));
        insights.add(new HealthInsightDto("WORKOUT_REGULARITY", "Sport regularity", "Days with recorded sessions / days in period.",
                adherence.sportRegularity(), "%", periodDto, null, adherence.sportDataAvailable(), "Days with sessions / period; no recording is not no activity"));
        if (body.dataAvailable()) {
            insights.add(new HealthInsightDto("WEIGHT_PROGRESSION", "Weight progression", "Change between first and last weight in period.",
                    body.weightChangeKg(), "kg", periodDto, body.weightChangeKg() == null || body.weightChangeKg().compareTo(BigDecimal.ZERO) == 0 ? null : body.weightChangeKg().compareTo(BigDecimal.ZERO) > 0 ? "UP" : "DOWN",
                    body.weightChangeKg() != null, "last-first; no medical diagnosis"));
        }
        insights.add(new HealthInsightDto("CALORIE_TARGET_PROGRESS", "Calorie target progress", "Total consumed / total target when every day has a target.",
                nutrition.completionPercentage(), "%", periodDto, null, nutrition.targetsAvailable() && nutrition.targetCaloriesTotal() != null, "Consumption / total target; no invented target"));
        return new HealthInsightsResponseDto(periodDto, insights, insights.stream().anyMatch(HealthInsightDto::dataAvailable));
    }
}
