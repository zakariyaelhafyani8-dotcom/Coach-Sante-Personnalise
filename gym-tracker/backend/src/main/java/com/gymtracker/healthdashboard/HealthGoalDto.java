package com.gymtracker.healthdashboard;

import java.math.BigDecimal;
import java.time.LocalDate;

public record HealthGoalDto(
        Long id,
        String goalType,
        String category,
        String targetMetric,
        BigDecimal targetValue,
        String unit,
        BigDecimal currentValue,
        BigDecimal progressPercentage,
        LocalDate effectiveFrom,
        Boolean active,
        Long version,
        String notes,
        boolean progressAvailable,
        String explanation
) {}
