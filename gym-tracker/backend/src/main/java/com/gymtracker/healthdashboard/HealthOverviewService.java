package com.gymtracker.healthdashboard;

import com.gymtracker.model.User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class HealthOverviewService {

    private final HealthNutritionAggregationService nutritionService;
    private final HealthWorkoutAggregationService workoutService;
    private final HealthBodyProgressService bodyService;
    private final HealthGoalService goalService;
    private final HealthAdherenceService adherenceService;

    public HealthOverviewService(HealthNutritionAggregationService nutritionService,
                                 HealthWorkoutAggregationService workoutService,
                                 HealthBodyProgressService bodyService,
                                 HealthGoalService goalService,
                                 HealthAdherenceService adherenceService) {
        this.nutritionService = nutritionService;
        this.workoutService = workoutService;
        this.bodyService = bodyService;
        this.goalService = goalService;
        this.adherenceService = adherenceService;
    }

    @Transactional(readOnly = true)
    public HealthOverviewDto overview(User user, HealthPeriodResolver.HealthPeriod period, String timezone) {
        HealthNutritionSummaryDto nutrition = nutritionService.aggregate(user, period, timezone);
        HealthWorkoutSummaryDto workouts = workoutService.aggregate(user, period);
        HealthBodyProgressDto body = bodyService.aggregate(user, period);
        HealthGoalsSummaryDto goals = goalService.aggregate(user, period.end(), period);
        HealthAdherenceDto adherence = adherenceService.aggregate(user, period);
        HealthPeriodDto periodDto = new HealthPeriodDto(period.end(), period.start(), period.end(), period.zone().getId(), period.periodName(), period.days());
        HealthDataAvailabilityDto availability = new HealthDataAvailabilityDto(
                nutrition.dataAvailable(), workouts.dataAvailable(), body.dataAvailable(), goals.dataAvailable(),
                !nutrition.hasPartialNutritionData(), !workouts.hasUnknownData(), workouts.volumeDataAvailable(),
                nutrition.dataAvailable() || workouts.dataAvailable() || body.dataAvailable() || goals.dataAvailable()
        );
        return new HealthOverviewDto(periodDto, nutrition, workouts, body, goals, adherence, true, availability);
    }
}
