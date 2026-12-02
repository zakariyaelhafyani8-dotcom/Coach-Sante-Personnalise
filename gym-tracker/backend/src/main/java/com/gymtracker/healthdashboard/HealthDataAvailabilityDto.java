package com.gymtracker.healthdashboard;

public record HealthDataAvailabilityDto(
        boolean nutrition,
        boolean workouts,
        boolean bodyProgress,
        boolean activeGoals,
        boolean completeNutrition,
        boolean completeWorkoutDuration,
        boolean completeVolume,
        boolean dataAvailable
) {}
