package com.gymtracker.healthdashboard;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record HealthTrendPointDto(
        LocalDate date,
        BigDecimal value,
        String unit,
        boolean dataAvailable,
        boolean hasPartialNutritionData,
        String source
) {}
