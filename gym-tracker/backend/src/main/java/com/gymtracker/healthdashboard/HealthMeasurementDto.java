package com.gymtracker.healthdashboard;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record HealthMeasurementDto(
        String metric,
        String label,
        String unit,
        BigDecimal firstValue,
        BigDecimal lastValue,
        LocalDate firstDate,
        LocalDate lastDate,
        BigDecimal change,
        BigDecimal changePercentage,
        long records,
        boolean dataAvailable,
        List<HealthMeasurementPointDto> history
) {}
