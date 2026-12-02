package com.gymtracker.foodtracking;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface FoodEntryRepository extends JpaRepository<FoodEntry, Long> {

    Optional<FoodEntry> findByIdAndMealLogId(Long id, Long mealLogId);

    List<FoodEntry> findByMealLogIdOrderByIdAsc(Long mealLogId);

    Optional<FoodEntry> findBySourceMealItemId(Long sourceMealItemId);

    @Query("""
            SELECT e FROM FoodEntry e
            JOIN e.mealLog m
            WHERE m.user.id = :userId AND m.mealDate = :mealDate
            ORDER BY m.mealTime ASC, m.createdAt ASC, e.id ASC
            """)
    List<FoodEntry> findUserEntriesByMealDate(@Param("userId") Long userId, @Param("mealDate") LocalDate mealDate);

    @Query("""
            SELECT e FROM FoodEntry e
            JOIN e.mealLog m
            WHERE m.user.id = :userId AND m.mealDate BETWEEN :from AND :to
            ORDER BY m.mealDate ASC, m.mealTime ASC, m.createdAt ASC, e.id ASC
            """)
    List<FoodEntry> findUserEntriesByMealDateRange(
            @Param("userId") Long userId, @Param("from") LocalDate from, @Param("to") LocalDate to);
}
