package com.gymtracker.foodtracking;

import com.gymtracker.model.User;
import com.gymtracker.profile.UserGoal;
import com.gymtracker.profile.UserGoalRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Service
public class NutritionGoalService {

    public static final String NUTRITION_GOAL_TYPE = "NUTRITION";

    private final UserGoalRepository userGoalRepository;

    public NutritionGoalService(UserGoalRepository userGoalRepository) {
        this.userGoalRepository = userGoalRepository;
    }

    @Transactional(readOnly = true)
    public Optional<NutritionGoalDto> getActiveGoal(User user, LocalDate effectiveOn) {
        LocalDate date = effectiveOn != null ? effectiveOn : LocalDate.now();
        return activeGoals(user).stream()
                .filter(goal -> goal.getEffectiveFrom() == null || !goal.getEffectiveFrom().isAfter(date))
                .max(Comparator.comparing(UserGoal::getEffectiveFrom)
                        .thenComparing(UserGoal::getCreatedAt)
                        .thenComparing(UserGoal::getId, Comparator.nullsFirst(Comparator.naturalOrder())))
                .map(this::toDto);
    }

    @Transactional
    public NutritionGoalDto updateGoal(User user, UpdateNutritionGoalRequest request) {
        LocalDate effectiveFrom = request.getEffectiveFrom() != null ? request.getEffectiveFrom() : LocalDate.now();
        List<UserGoal> active = activeGoals(user);
        Optional<UserGoal> samePeriod = active.stream()
                .filter(goal -> effectiveFrom.equals(goal.getEffectiveFrom()))
                .findFirst();

        UserGoal goal;
        if (samePeriod.isPresent()) {
            goal = samePeriod.get();
        } else {
            for (UserGoal existing : active) {
                existing.setActive(false);
                userGoalRepository.save(existing);
            }
            goal = new UserGoal();
            goal.setUser(user);
            goal.setGoalType(NUTRITION_GOAL_TYPE);
            goal.setEffectiveFrom(effectiveFrom);
        }
        goal.setActive(true);
        goal.setEffectiveFrom(effectiveFrom);
        goal.setDailyCalorieTarget(integerValue(request.getDailyCalories()));
        goal.setDailyProteinG(integerValue(request.getProteinGoal()));
        goal.setDailyCarbohydrateG(request.getCarbohydrateGoal());
        goal.setDailyFatG(request.getFatGoal());
        goal.setDailyFiberG(request.getFiberGoal());
        return toDto(userGoalRepository.save(goal));
    }

    private List<UserGoal> activeGoals(User user) {
        return userGoalRepository.findByUserIdOrderByCreatedAtDesc(user.getId()).stream()
                .filter(goal -> NUTRITION_GOAL_TYPE.equals(goal.getGoalType()))
                .filter(goal -> Boolean.TRUE.equals(goal.getActive()))
                .toList();
    }

    private Integer integerValue(BigDecimal value) {
        return value == null ? null : value.setScale(0, RoundingMode.HALF_UP).intValueExact();
    }

    private NutritionGoalDto toDto(UserGoal goal) {
        return new NutritionGoalDto(
                goal.getId(),
                goal.getDailyCalorieTarget() != null ? BigDecimal.valueOf(goal.getDailyCalorieTarget()) : null,
                goal.getDailyProteinG() != null ? BigDecimal.valueOf(goal.getDailyProteinG()) : null,
                goal.getDailyCarbohydrateG(),
                goal.getDailyFatG(),
                goal.getDailyFiberG(),
                goal.getEffectiveFrom(),
                goal.getActive(),
                goal.getVersion()
        );
    }
}
