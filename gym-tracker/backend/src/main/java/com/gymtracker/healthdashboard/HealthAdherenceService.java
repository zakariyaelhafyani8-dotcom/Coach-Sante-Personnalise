package com.gymtracker.healthdashboard;

import com.gymtracker.foodtracking.MealLog;
import com.gymtracker.foodtracking.MealLogRepository;
import com.gymtracker.foodtracking.NutritionCalculationService;
import com.gymtracker.foodtracking.NutritionGoalDto;import com.gymtracker.foodtracking.NutritionGoalService;
import com.gymtracker.model.User;
import com.gymtracker.model.WorkoutSession;
import com.gymtracker.profile.UserGoalRepository;
import com.gymtracker.repository.WorkoutSessionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

@Service
public class HealthAdherenceService {

    private final MealLogRepository mealLogRepository;
    private final WorkoutSessionRepository workoutSessionRepository;
    private final NutritionGoalService nutritionGoalService;
    private final UserGoalRepository userGoalRepository;

    public HealthAdherenceService(MealLogRepository mealLogRepository,
                                  WorkoutSessionRepository workoutSessionRepository,
                                  NutritionGoalService nutritionGoalService,
                                  UserGoalRepository userGoalRepository) {
        this.mealLogRepository = mealLogRepository;
        this.workoutSessionRepository = workoutSessionRepository;
        this.nutritionGoalService = nutritionGoalService;
        this.userGoalRepository = userGoalRepository;
    }

    @Transactional(readOnly = true)
    public HealthAdherenceDto aggregate(User user, HealthPeriodResolver.HealthPeriod period) {
        List<MealLog> meals = mealLogRepository.findByUserIdAndMealDateBetweenOrderByMealDateAscMealTimeAscCreatedAtAsc(user.getId(), period.start(), period.end());
        List<WorkoutSession> sessions = workoutSessionRepository.findByUserIdAndSessionDateBetweenOrderBySessionDateAsc(user.getId(), period.start(), period.end());
        TreeSet<LocalDate> mealDays = new TreeSet<>();
        for (MealLog meal : meals) if (!meal.getFoodEntries().isEmpty()) mealDays.add(meal.getMealDate());
        TreeSet<LocalDate> workoutDays = new TreeSet<>();
        for (WorkoutSession session : sessions) workoutDays.add(session.getSessionDate());
        Set<LocalDate> activeDays = new HashSet<>(mealDays);
        activeDays.addAll(workoutDays);
        int days = period.days();
        Long sessionsTarget = userGoalRepository.findByUserIdOrderByCreatedAtDesc(user.getId()).stream()
                .filter(goal -> Boolean.TRUE.equals(goal.getActive()))
                .filter(goal -> !goal.getEffectiveFrom().isAfter(period.end()))
                .filter(goal -> !NutritionGoalService.NUTRITION_GOAL_TYPE.equals(goal.getGoalType()))
                .map(com.gymtracker.profile.UserGoal::getWeeklyWorkoutTarget)
                .filter(java.util.Objects::nonNull)
                .findFirst().map(Integer::longValue).orElse(null);
        Long sessionsCompleted = (long) sessions.size();
        BigDecimal sportAdherence = sessionsTarget == null || sessionsTarget <= 0 ? null
                : BigDecimal.valueOf(sessionsCompleted).multiply(BigDecimal.valueOf(100)).divide(BigDecimal.valueOf(sessionsTarget), NutritionCalculationService.ROUNDING_SCALE, RoundingMode.HALF_UP);
        BigDecimal nutritionAdherence = null;
        boolean dataAvailable = !mealDays.isEmpty() || !workoutDays.isEmpty();
        BigDecimal nutritionRegularity = rate(mealDays.size(), days);
        BigDecimal sportRegularity = rate(workoutDays.size(), days);
        BigDecimal activeRegularity = rate(activeDays.size(), days);
        return new HealthAdherenceDto(
                period.start(), period.end(), days,
                mealDays.size(), workoutDays.size(), activeDays.size(),
                days - mealDays.size(), days - workoutDays.size(), days - activeDays.size(),
                nutritionRegularity, sportRegularity, activeRegularity,
                sessionsCompleted, sessionsTarget, sportAdherence, nutritionAdherence,
                consecutive(mealDays, period.end()), consecutive(workoutDays, period.end()), consecutive(activeDays, period.end()),
                !mealDays.isEmpty(), !workoutDays.isEmpty(), true, dataAvailable,
                new ArrayList<>(mealDays), new ArrayList<>(workoutDays), new ArrayList<>(activeDays.stream().sorted().toList()),
                "No recorded data is not proof of no activity; target adherence only when target is reliable"
        );
    }

    private BigDecimal rate(long numerator, int denominator) { return denominator <= 0 ? null : BigDecimal.valueOf(numerator).multiply(BigDecimal.valueOf(100)).divide(BigDecimal.valueOf(denominator), NutritionCalculationService.ROUNDING_SCALE, RoundingMode.HALF_UP); }
    private long consecutive(Set<LocalDate> days, LocalDate end) { LocalDate cursor = end; long count = 0; while (days.contains(cursor)) { count++; cursor = cursor.minusDays(1); } return count; }
}
