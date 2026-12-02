package com.gymtracker.program;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProgramAdaptationHistoryRepository extends JpaRepository<ProgramAdaptationHistory, Long> {

    List<ProgramAdaptationHistory> findByProgramIdOrderByCreatedAtDesc(Long programId);
}
