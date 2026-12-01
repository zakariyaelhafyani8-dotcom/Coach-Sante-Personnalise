package com.gymtracker.lifestyle;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface LifestyleRecordRepository extends JpaRepository<LifestyleRecord, Long> {
    List<LifestyleRecord> findByUserIdOrderByRecordedDateDescCreatedAtDesc(Long userId);
    Optional<LifestyleRecord> findFirstByUserIdOrderByRecordedDateDescCreatedAtDesc(Long userId);
}
