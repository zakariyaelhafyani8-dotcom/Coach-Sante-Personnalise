package com.gymtracker.healthdashboard;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record HealthTrendDto(
        String metric,
        String unit,
        HealthPeriodDto period,
        List<HealthTrendPointDto> points,
        boolean dataAvailable,
        boolean hasPartialNutritionData,
        BigDecimal firstValue,
        BigDecimal lastValue,
        BigDecimal change,
        BigDecimal changePercentage,
        String trend
) {}
