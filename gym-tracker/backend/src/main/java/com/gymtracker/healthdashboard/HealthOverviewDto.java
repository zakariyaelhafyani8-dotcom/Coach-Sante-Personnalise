package com.gymtracker.healthdashboard;

public record HealthOverviewDto(
        HealthPeriodDto period,
        HealthNutritionSummaryDto nutrition,
        HealthWorkoutSummaryDto workouts,
        HealthBodyProgressDto bodyProgress,
        HealthGoalsSummaryDto goals,
        HealthAdherenceDto adherence,
        boolean trendsAvailable,
        HealthDataAvailabilityDto availability
) {}
