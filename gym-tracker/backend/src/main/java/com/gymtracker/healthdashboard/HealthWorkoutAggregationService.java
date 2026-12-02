package com.gymtracker.healthdashboard;

import com.gymtracker.model.WorkoutExercise;
import com.gymtracker.model.WorkoutSession;
import com.gymtracker.model.ExerciseSet;
import com.gymtracker.model.User;
import com.gymtracker.repository.WorkoutSessionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;

@Service
public class HealthWorkoutAggregationService {

    private final WorkoutSessionRepository workoutSessionRepository;

    public HealthWorkoutAggregationService(WorkoutSessionRepository workoutSessionRepository) {
        this.workoutSessionRepository = workoutSessionRepository;
    }

    @Transactional(readOnly = true)
    public HealthWorkoutSummaryDto aggregate(User user, HealthPeriodResolver.HealthPeriod period) {
        List<WorkoutSession> sessions = workoutSessionRepository.findByUserIdAndSessionDateBetweenOrderBySessionDateAsc(
                user.getId(), period.start(), period.end());
        long totalExercises = 0;
        long totalSets = 0;
        long totalReps = 0;
        BigDecimal totalDuration = BigDecimal.ZERO;
        BigDecimal totalVolume = BigDecimal.ZERO;
        long durationRecorded = 0;
        boolean volumeAvailable = true;
        TreeSet<LocalDate> workoutDays = new TreeSet<>();
        Map<String, Long> sessionTypes = new TreeMap<>();

        for (WorkoutSession session : sessions) {
            workoutDays.add(session.getSessionDate());
            if (session.getDurationMinutes() != null) {
                totalDuration = totalDuration.add(BigDecimal.valueOf(session.getDurationMinutes()));
                durationRecorded++;
            }
            for (WorkoutExercise exercise : session.getWorkoutExercises()) {
                totalExercises++;
                for (ExerciseSet set : exercise.getExerciseSets()) {
                    totalSets++;
                    totalReps += set.getReps();
                    if (Boolean.TRUE.equals(set.getIsWarmup())) continue;
                    if (set.getWeightKg() == null || set.getReps() == null) { volumeAvailable = false; continue; }
                    totalVolume = totalVolume.add(BigDecimal.valueOf(set.getWeightKg()).multiply(BigDecimal.valueOf(set.getReps())));
                }
            }
        }

        int periodDays = period.days();
        BigDecimal weeks = BigDecimal.valueOf(periodDays).divide(BigDecimal.valueOf(7), 6, RoundingMode.HALF_UP);
        BigDecimal sessionsPerWeek = weeks.compareTo(BigDecimal.ZERO) == 0 ? null
                : BigDecimal.valueOf(sessions.size()).divide(weeks, 6, RoundingMode.HALF_UP);
        boolean durationData = durationRecorded > 0;
        boolean hasVolume = totalSets > 0 && volumeAvailable;
        List<LocalDate> days = new ArrayList<>(workoutDays);

        return new HealthWorkoutSummaryDto(
                period.start(), period.end(), periodDays,
                sessions.size(), sessionsPerWeek, sessionsPerWeek,
                durationData ? scale(totalDuration) : null,
                durationData ? scale(totalDuration.divide(BigDecimal.valueOf(durationRecorded), 6, RoundingMode.HALF_UP)) : null,
                durationRecorded, durationData,
                totalExercises, totalSets, totalReps,
                hasVolume ? scale(totalVolume) : null, "kg", hasVolume,
                workoutDays.size(), workoutDays.size(), days, sessionTypes, false, false, !sessions.isEmpty(), !durationData || !hasVolume
        );
    }

    private BigDecimal scale(BigDecimal value) { return value.setScale(6, RoundingMode.HALF_UP); }
}
