package com.gymtracker.program;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface WorkoutProgramRepository extends JpaRepository<WorkoutProgram, Long> {

    List<WorkoutProgram> findByUserIdOrderByCreatedAtDesc(Long userId);

    Optional<WorkoutProgram> findByIdAndUserId(Long id, Long userId);

    Optional<WorkoutProgram> findFirstByUserIdAndIdempotencyKey(Long userId, String idempotencyKey);

    List<WorkoutProgram> findByStatus(String status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from WorkoutProgram p where p.id = :id")
    Optional<WorkoutProgram> findByIdForUpdate(@Param("id") Long id);
}
