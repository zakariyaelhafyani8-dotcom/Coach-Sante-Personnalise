package com.gymtracker.repository;

import com.gymtracker.model.WorkoutSession;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface WorkoutSessionRepository extends JpaRepository<WorkoutSession, Long> {

    List<WorkoutSession> findByUserIdOrderBySessionDateDesc(Long userId);

    @EntityGraph(attributePaths = {"workoutExercises", "workoutExercises.exercise"})
    List<WorkoutSession> findByUserIdAndSessionDateBetweenOrderBySessionDateAsc(Long userId, LocalDate startDate, LocalDate endDate);

    List<WorkoutSession> findByUserIdAndProgramVersionIdOrderBySessionDateAsc(Long userId, Long programVersionId);

    @Query("SELECT COUNT(ws) FROM WorkoutSession ws WHERE ws.user.id = :userId AND ws.sessionDate >= :since")
    long countSessionsSince(@Param("userId") Long userId, @Param("since") LocalDate since);
}
