package com.gymtracker.healthdashboard;

public record HealthDashboardDto(
        HealthPeriodDto period,
        HealthNutritionSummaryDto nutrition,
        HealthWorkoutSummaryDto workouts,
        HealthBodyProgressDto bodyProgress,
        HealthGoalsSummaryDto goals,
        HealthAdherenceDto adherence,
        boolean trendsAvailable,
        HealthDataAvailabilityDto availability
) {}
