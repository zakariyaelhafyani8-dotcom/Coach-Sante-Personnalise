package com.gymtracker.healthdashboard;

import java.util.List;

public record HealthInsightsResponseDto(
        HealthPeriodDto period,
        List<HealthInsightDto> insights,
        boolean dataAvailable
) {}
