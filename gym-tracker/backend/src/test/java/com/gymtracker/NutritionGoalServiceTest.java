package com.gymtracker;

import com.gymtracker.foodtracking.NutritionGoalService;
import com.gymtracker.foodtracking.UpdateNutritionGoalRequest;
import com.gymtracker.model.User;
import com.gymtracker.profile.UserGoal;
import com.gymtracker.profile.UserGoalRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class NutritionGoalServiceTest {

    @Mock
    private UserGoalRepository repository;

    @Test
    void activeGoalUsesLatestEffectivePeriodForUser() {
        User user = new User("goals@test.com", "secret123", "Goals");
        user.setId(1L);
        UserGoal old = goal(user, LocalDate.of(2026, 1, 1), 2000);
        UserGoal current = goal(user, LocalDate.of(2026, 2, 1), 2500);
        current.setDailyFiberG(new BigDecimal("30"));
        when(repository.findByUserIdOrderByCreatedAtDesc(1L)).thenReturn(List.of(old, current));

        NutritionGoalService service = new NutritionGoalService(repository);
        var result = service.getActiveGoal(user, LocalDate.of(2026, 3, 1)).orElseThrow();

        assertEquals(new BigDecimal("2500"), result.dailyCalories());
        assertEquals(new BigDecimal("30"), result.fiberGoal());
    }

    @Test
    void updateCreatesNutritionGoalAndDeactivatesContradictoryActiveGoal() {
        User user = new User("goals@test.com", "secret123", "Goals");
        user.setId(1L);
        List<UserGoal> saved = new ArrayList<>();
        UserGoal existing = goal(user, LocalDate.of(2026, 1, 1), 2000);
        when(repository.findByUserIdOrderByCreatedAtDesc(1L)).thenReturn(List.of(existing));
        when(repository.save(any(UserGoal.class))).thenAnswer(invocation -> {
            UserGoal goal = invocation.getArgument(0);
            if (goal.getId() == null) goal.setId(99L);
            saved.add(goal);
            return goal;
        });

        UpdateNutritionGoalRequest request = new UpdateNutritionGoalRequest();
        request.setDailyCalories(new BigDecimal("2400"));
        request.setProteinGoal(new BigDecimal("150"));
        request.setCarbohydrateGoal(new BigDecimal("250"));
        request.setFatGoal(new BigDecimal("70"));
        request.setFiberGoal(new BigDecimal("30"));
        request.setEffectiveFrom(LocalDate.of(2026, 12, 1));

        NutritionGoalService service = new NutritionGoalService(repository);
        var result = service.updateGoal(user, request);

        assertEquals(2400, result.dailyCalories().intValue());
        assertEquals(150, result.proteinGoal().intValue());
        assertEquals(new BigDecimal("250"), result.carbohydrateGoal());
        assertEquals(LocalDate.of(2026, 12, 1), result.effectiveFrom());
        assertFalse(existing.getActive());
        assertTrue(result.active());
    }

    private UserGoal goal(User user, LocalDate effectiveFrom, int calories) {
        UserGoal goal = new UserGoal();
        goal.setUser(user);
        goal.setGoalType(NutritionGoalService.NUTRITION_GOAL_TYPE);
        goal.setActive(true);
        goal.setEffectiveFrom(effectiveFrom);
        goal.setDailyCalorieTarget(calories);
        goal.setCreatedAt(effectiveFrom.atStartOfDay());
        return goal;
    }
}
