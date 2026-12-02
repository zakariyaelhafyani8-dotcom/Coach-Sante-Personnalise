package com.gymtracker.healthdashboard;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record HealthAdherenceDto(
        LocalDate start,
        LocalDate end,
        int periodDays,
        long daysWithMeals,
        long daysWithWorkouts,
        long activeDays,
        long daysWithNoRecordedMeals,
        long daysWithNoRecordedWorkouts,
        long unrecordedDays,
        BigDecimal nutritionRegularity,
        BigDecimal sportRegularity,
        BigDecimal activeDayRegularity,
        Long sessionsCompleted,
        Long sessionsTarget,
        BigDecimal sportAdherence,
        BigDecimal nutritionAdherence,
        long consecutiveMealDays,
        long consecutiveWorkoutDays,
        long consecutiveActiveDays,
        boolean nutritionDataAvailable,
        boolean sportDataAvailable,
        boolean denominatorReliable,
        boolean dataAvailable,
        List<LocalDate> mealDays,
        List<LocalDate> workoutDays,
        List<LocalDate> activeDayList,
        String explanation
) {}
