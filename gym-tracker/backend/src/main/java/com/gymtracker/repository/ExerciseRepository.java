package com.gymtracker.repository;

import com.gymtracker.model.Exercise;
import com.gymtracker.model.MuscleGroup;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ExerciseRepository extends JpaRepository<Exercise, Long> {

    Optional<Exercise> findByExternalId(String externalId);
    Optional<Exercise> findFirstByNameIgnoreCase(String name);

    @Query("SELECT e FROM Exercise e WHERE (e.user IS NULL OR e.user.id = :userId) ORDER BY e.name ASC")
    List<Exercise> findAllAvailableForUser(@Param("userId") Long userId);

    @Query("SELECT e FROM Exercise e WHERE (e.user IS NULL OR e.user.id = :userId) AND e.muscleGroup = :muscleGroup ORDER BY e.name ASC")
    List<Exercise> findByMuscleGroupForUser(@Param("userId") Long userId, @Param("muscleGroup") MuscleGroup muscleGroup);

    @Query("SELECT e FROM Exercise e WHERE (e.user IS NULL OR e.user.id = :userId) AND " +
           "(LOWER(e.name) LIKE LOWER(CONCAT('%', :query, '%')) OR LOWER(e.description) LIKE LOWER(CONCAT('%', :query, '%'))) " +
           "ORDER BY e.name ASC")
    List<Exercise> searchExercises(@Param("userId") Long userId, @Param("query") String query);
}
