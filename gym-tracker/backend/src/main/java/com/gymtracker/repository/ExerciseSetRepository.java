package com.gymtracker.repository;

import com.gymtracker.model.ExerciseSet;
import com.gymtracker.model.MuscleGroup;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface ExerciseSetRepository extends JpaRepository<ExerciseSet, Long> {

    @Query("SELECT s FROM ExerciseSet s " +
           "JOIN FETCH s.workoutExercise we " +
           "JOIN FETCH we.workoutSession ws " +
           "JOIN FETCH we.exercise e " +
           "WHERE ws.user.id = :userId AND ws.sessionDate BETWEEN :startDate AND :endDate " +
           "ORDER BY ws.sessionDate ASC, we.orderIndex ASC, s.setNumber ASC")
    List<ExerciseSet> findUserSetsBetweenDates(@Param("userId") Long userId,
                                              @Param("startDate") LocalDate startDate,
                                              @Param("endDate") LocalDate endDate);

    @Query("SELECT s FROM ExerciseSet s " +
           "JOIN FETCH s.workoutExercise we " +
           "JOIN FETCH we.workoutSession ws " +
           "JOIN FETCH we.exercise e " +
           "WHERE ws.user.id = :userId AND (e.muscleGroup = :muscleGroup OR e.secondaryMuscle = :muscleGroup) " +
           "AND ws.sessionDate BETWEEN :startDate AND :endDate " +
           "ORDER BY ws.sessionDate ASC, we.orderIndex ASC, s.setNumber ASC")
    List<ExerciseSet> findUserSetsByMuscleGroupBetweenDates(@Param("userId") Long userId,
                                                           @Param("muscleGroup") MuscleGroup muscleGroup,
                                                           @Param("startDate") LocalDate startDate,
                                                           @Param("endDate") LocalDate endDate);

    @Query("SELECT s FROM ExerciseSet s " +
           "JOIN FETCH s.workoutExercise we " +
           "JOIN FETCH we.workoutSession ws " +
           "JOIN FETCH we.exercise e " +
           "WHERE ws.user.id = :userId AND e.id = :exerciseId " +
           "ORDER BY ws.sessionDate ASC, s.setNumber ASC")
    List<ExerciseSet> findUserSetsByExerciseId(@Param("userId") Long userId, @Param("exerciseId") Long exerciseId);
}
