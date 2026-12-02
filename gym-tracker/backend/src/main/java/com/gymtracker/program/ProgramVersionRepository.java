package com.gymtracker.program;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProgramVersionRepository extends JpaRepository<ProgramVersion, Long> {

    List<ProgramVersion> findByProgramIdOrderByVersionNumberDesc(Long programId);

    Optional<ProgramVersion> findTopByProgramIdOrderByVersionNumberDesc(Long programId);

    Optional<ProgramVersion> findByProgramIdAndVersionNumber(Long programId, Integer versionNumber);
}
