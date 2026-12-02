package com.gymtracker.program;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProgramFeedbackRepository extends JpaRepository<ProgramFeedback, Long> {

    List<ProgramFeedback> findByUserIdOrderByCreatedAtDesc(Long userId);

    List<ProgramFeedback> findByProgramIdOrderByCreatedAtDesc(Long programId);
}
