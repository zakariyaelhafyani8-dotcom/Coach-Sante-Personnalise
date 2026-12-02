package com.gymtracker.foodtracking;

import java.math.BigDecimal;

public record MacroSummaryDto(
        BigDecimal consumed,
        BigDecimal target
) {}
