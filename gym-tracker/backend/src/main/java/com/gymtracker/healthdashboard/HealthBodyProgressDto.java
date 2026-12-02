package com.gymtracker.healthdashboard;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record HealthBodyProgressDto(
        LocalDate start,
        LocalDate end,
        BigDecimal latestWeightKg,
        BigDecimal firstWeightKgInPeriod,
        BigDecimal lastWeightKgInPeriod,
        BigDecimal weightChangeKg,
        BigDecimal weightChangePercentage,
        LocalDate lastWeightRecordDate,
        long records,
        boolean dataAvailable,
        List<HealthMeasurementDto> measurements,
        List<HealthMeasurementPointDto> history
) {}
