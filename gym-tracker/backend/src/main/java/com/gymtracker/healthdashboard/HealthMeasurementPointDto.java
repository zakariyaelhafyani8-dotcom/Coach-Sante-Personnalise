package com.gymtracker.healthdashboard;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record HealthMeasurementPointDto(
        LocalDate date,
        String metric,
        BigDecimal value,
        String unit
) {}
