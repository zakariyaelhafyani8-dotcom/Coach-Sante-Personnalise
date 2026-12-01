package com.gymtracker.nutrition;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FoodItemRepository extends JpaRepository<FoodItem, Long> {
    Optional<FoodItem> findBySlug(String slug);
    List<FoodItem> findByCategoryIgnoreCaseOrderByNameAsc(String category);
    List<FoodItem> findByNameContainingIgnoreCaseOrderByNameAsc(String name);
}
