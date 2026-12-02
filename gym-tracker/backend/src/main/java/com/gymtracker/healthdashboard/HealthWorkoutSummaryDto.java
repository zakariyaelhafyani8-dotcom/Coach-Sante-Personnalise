package com.gymtracker.healthdashboard;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public record HealthWorkoutSummaryDto(
        LocalDate start,
        LocalDate end,
        int periodDays,
        long totalSessions,
        BigDecimal sessionsPerWeek,
        BigDecimal averageSessionsPerWeek,
        BigDecimal totalDurationMinutes,
        BigDecimal averageDurationMinutes,
        long durationRecordedSessions,
        boolean durationDataAvailable,
        long totalExercises,
        long totalSets,
        long totalReps,
        BigDecimal totalVolumeKg,
        String volumeUnit,
        boolean volumeDataAvailable,
        long daysTraining,
        long activeDays,
        List<LocalDate> workoutDays,
        Map<String, Long> sessionTypeDistribution,
        boolean sessionTypeAvailable,
        boolean completedStatusAvailable,
        boolean dataAvailable,
        boolean hasUnknownData
) {}
