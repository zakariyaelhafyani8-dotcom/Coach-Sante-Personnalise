package com.gymtracker.lifestyle;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DailyActivityRepository extends JpaRepository<DailyActivity, Long> {
    List<DailyActivity> findByUserIdOrderByActivityDateDescCreatedAtDesc(Long userId);
}
