package com.gymtracker.foodtracking;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface MealLogRepository extends JpaRepository<MealLog, Long> {

    Optional<MealLog> findByIdAndUserId(Long id, Long userId);

    @EntityGraph(attributePaths = {"foodEntries"})
    Optional<MealLog> findWithEntriesByIdAndUserId(Long id, Long userId);

    @EntityGraph(attributePaths = {"foodEntries"})
    List<MealLog> findByUserIdAndMealDateBetweenOrderByMealDateAscMealTimeAscCreatedAtAsc(
            Long userId, LocalDate from, LocalDate to);

    @EntityGraph(attributePaths = {"foodEntries"})
    List<MealLog> findByUserIdAndMealDateOrderByMealTimeAscCreatedAtAsc(Long userId, LocalDate mealDate);

    @EntityGraph(attributePaths = {"foodEntries"})
    List<MealLog> findByUserIdAndMealDateAndMealTypeOrderByMealTimeAscCreatedAtAsc(
            Long userId, LocalDate mealDate, MealType mealType);

    @EntityGraph(attributePaths = {"foodEntries"})
    Page<MealLog> findByUserIdAndMealDateBetween(Long userId, LocalDate from, LocalDate to, Pageable pageable);

    @EntityGraph(attributePaths = {"foodEntries"})
    Page<MealLog> findByUserIdAndMealDateBetweenAndMealType(
            Long userId, LocalDate from, LocalDate to, MealType mealType, Pageable pageable);

    @Query("SELECT COUNT(m) FROM MealLog m WHERE m.user.id = :userId AND m.mealDate BETWEEN :from AND :to")
    long countByUserAndDateRange(@Param("userId") Long userId, @Param("from") LocalDate from, @Param("to") LocalDate to);
}
