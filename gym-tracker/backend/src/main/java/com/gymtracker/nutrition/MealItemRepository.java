package com.gymtracker.nutrition;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface MealItemRepository extends JpaRepository<MealItem, Long> {
    Optional<MealItem> findByIdAndNutritionPlanId(Long id, Long nutritionPlanId);
}
