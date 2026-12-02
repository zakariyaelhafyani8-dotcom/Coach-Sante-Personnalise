package com.gymtracker.foodtracking;

import java.math.BigDecimal;

public record CaloriesSummaryDto(
        BigDecimal consumed,
        BigDecimal target,
        BigDecimal remaining,
        BigDecimal completionPercentage
) {}
