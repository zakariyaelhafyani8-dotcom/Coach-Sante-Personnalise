package com.gymtracker.healthdashboard;

import com.gymtracker.foodtracking.NutritionGoalDto;

import java.util.List;

public record HealthGoalsSummaryDto(
        List<HealthGoalDto> activeGoals,
        NutritionGoalDto nutritionGoal,
        List<HealthGoalDto> sportGoals,
        List<HealthGoalDto> bodyGoals,
        int activeGoalCount,
        boolean nutritionGoalAvailable,
        boolean sportGoalAvailable,
        boolean bodyGoalAvailable,
        boolean dataAvailable
) {}
