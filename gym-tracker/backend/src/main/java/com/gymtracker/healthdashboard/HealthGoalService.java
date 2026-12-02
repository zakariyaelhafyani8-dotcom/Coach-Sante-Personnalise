package com.gymtracker.healthdashboard;

import com.gymtracker.foodtracking.NutritionGoalDto;
import com.gymtracker.foodtracking.NutritionGoalService;
import com.gymtracker.model.User;
import com.gymtracker.profile.UserGoal;
import com.gymtracker.profile.UserGoalRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;import java.util.List;

@Service
public class HealthGoalService {

    private final UserGoalRepository userGoalRepository;
    private final NutritionGoalService nutritionGoalService;

    public HealthGoalService(UserGoalRepository userGoalRepository, NutritionGoalService nutritionGoalService) {
        this.userGoalRepository = userGoalRepository;
        this.nutritionGoalService = nutritionGoalService;
    }

    @Transactional(readOnly = true)
    public HealthGoalsSummaryDto aggregate(User user, LocalDate effectiveOn, HealthPeriodResolver.HealthPeriod period) {
        List<UserGoal> goals = userGoalRepository.findByUserIdOrderByCreatedAtDesc(user.getId()).stream()
                .filter(goal -> Boolean.TRUE.equals(goal.getActive()))
                .filter(goal -> goal.getEffectiveFrom() == null || !goal.getEffectiveFrom().isAfter(effectiveOn))
                .filter(goal -> goal.getEffectiveFrom() == null || !goal.getEffectiveFrom().isAfter(period.end()))
                .toList();
        NutritionGoalDto nutritionGoal = nutritionGoalService.getActiveGoal(user, effectiveOn).orElse(null);
        List<HealthGoalDto> activeGoals = goals.stream().map(goal -> toDto(goal, null)).toList();
        List<HealthGoalDto> sportGoals = goals.stream()
                .filter(goal -> !NutritionGoalService.NUTRITION_GOAL_TYPE.equals(goal.getGoalType()))
                .filter(goal -> isSport(goal.getGoalType()) || goal.getWeeklyWorkoutTarget() != null)
                .map(goal -> toDto(goal, null)).toList();
        List<HealthGoalDto> bodyGoals = goals.stream()
                .filter(goal -> !NutritionGoalService.NUTRITION_GOAL_TYPE.equals(goal.getGoalType()))
                .filter(goal -> isBody(goal.getGoalType()) || goal.getTargetWeightKg() != null)
                .map(goal -> toDto(goal, null)).toList();
        return new HealthGoalsSummaryDto(activeGoals, nutritionGoal, sportGoals, bodyGoals,
                activeGoals.size(), nutritionGoal != null, !sportGoals.isEmpty(), !bodyGoals.isEmpty(), !activeGoals.isEmpty());
    }

    private HealthGoalDto toDto(UserGoal goal, BigDecimal current) {
        String type = goal.getGoalType();
        String category = NutritionGoalService.NUTRITION_GOAL_TYPE.equals(type) ? "NUTRITION" : isSport(type) ? "SPORT" : isBody(type) ? "BODY" : "OTHER";
        String metric = metric(goal);
        BigDecimal target = target(goal);
        return new HealthGoalDto(goal.getId(), type, category, metric, target, unit(metric), current, null,
                goal.getEffectiveFrom(), goal.getActive(), goal.getVersion(), goal.getNotes(), false, "Progress not calculable without a matching business source");
    }

    private String metric(UserGoal goal) {
        if (NutritionGoalService.NUTRITION_GOAL_TYPE.equals(goal.getGoalType())) return "NUTRITION";
        if (goal.getWeeklyWorkoutTarget() != null) return "WEEKLY_WORKOUT_TARGET";
        if (goal.getTargetWeightKg() != null) return "TARGET_WEIGHT";
        return goal.getGoalType();
    }

    private BigDecimal target(UserGoal goal) {
        if (goal.getWeeklyWorkoutTarget() != null) return BigDecimal.valueOf(goal.getWeeklyWorkoutTarget());
        if (goal.getTargetWeightKg() != null) return BigDecimal.valueOf(goal.getTargetWeightKg());
        return null;
    }

    private String unit(String metric) { return "TARGET_WEIGHT".equals(metric) ? "kg" : "WEEKLY_WORKOUT_TARGET".equals(metric) ? "sessions" : null; }

    private boolean isSport(String type) { return type != null && (type.contains("WORKOUT") || type.contains("STRENGTH") || type.contains("ENDURANCE") || type.contains("MUSCLE") || type.contains("FITNESS") || type.contains("ACTIVITY")); }
    private boolean isBody(String type) { return type != null && (type.contains("WEIGHT") || type.contains("MASS") || type.contains("BODY") || type.contains("FAT")); }
}
