package com.gymtracker.healthdashboard;

import java.util.List;

public record HealthTrendsResponseDto(
        HealthPeriodDto period,
        List<HealthTrendDto> trends,
        boolean dataAvailable
) {}
