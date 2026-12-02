package com.gymtracker.healthdashboard;

import java.time.LocalDate;
import java.util.List;

public record HealthPeriodDto(
        LocalDate referenceDate,
        LocalDate start,
        LocalDate end,
        String timezone,
        String period,
        int periodDays
) {}
