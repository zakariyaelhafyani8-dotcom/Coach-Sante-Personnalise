package com.gymtracker.healthdashboard;

public record HealthInsightDto(
        String type,
        String title,
        String description,
        Object value,
        String unit,
        HealthPeriodDto period,
        String severity,
        boolean dataAvailable,
        String explanation
) {}
