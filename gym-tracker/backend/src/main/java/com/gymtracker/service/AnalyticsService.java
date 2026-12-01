package com.gymtracker.service;

import com.gymtracker.dto.AnalyticsResponseDto;
import com.gymtracker.dto.GrowthDataPointDto;
import com.gymtracker.dto.MuscleStatsDto;
import com.gymtracker.dto.PersonalRecordDto;
import com.gymtracker.model.ExerciseSet;
import com.gymtracker.model.MuscleGroup;
import com.gymtracker.model.User;
import com.gymtracker.repository.ExerciseSetRepository;
import com.gymtracker.repository.WorkoutSessionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class AnalyticsService {

    private final ExerciseSetRepository exerciseSetRepository;
    private final WorkoutSessionRepository workoutSessionRepository;

    public AnalyticsService(ExerciseSetRepository exerciseSetRepository,
                            WorkoutSessionRepository workoutSessionRepository) {
        this.exerciseSetRepository = exerciseSetRepository;
        this.workoutSessionRepository = workoutSessionRepository;
    }

    @Transactional(readOnly = true)
    public AnalyticsResponseDto getAnalytics(User user, MuscleGroup muscleGroup, String periodStr) {
        AnalyticsResponseDto response = new AnalyticsResponseDto();
        LocalDate now = LocalDate.now();
        LocalDate startDate;

        String period = (periodStr != null) ? periodStr.toUpperCase() : "MONTH";
        switch (period) {
            case "WEEK":
                startDate = now.minusDays(7);
                break;
            case "3MONTHS":
                startDate = now.minusDays(90);
                break;
            case "YEAR":
                startDate = now.minusDays(365);
                break;
            case "ALL":
                startDate = now.minusYears(10);
                break;
            case "MONTH":
            default:
                period = "MONTH";
                startDate = now.minusDays(30);
                break;
        }

        response.setPeriod(period);
        response.setStartDate(startDate);
        response.setEndDate(now);
        response.setSelectedMuscle(muscleGroup);

        // Fetch sets for selected period and muscle
        List<ExerciseSet> periodSets;
        if (muscleGroup != null) {
            periodSets = exerciseSetRepository.findUserSetsByMuscleGroupBetweenDates(user.getId(), muscleGroup, startDate, now);
        } else {
            periodSets = exerciseSetRepository.findUserSetsBetweenDates(user.getId(), startDate, now);
        }

        // Fetch all-time sets for PRs and overall muscle distribution
        List<ExerciseSet> allTimeSets = exerciseSetRepository.findUserSetsBetweenDates(user.getId(), now.minusYears(10), now);

        // Build Timeline Data Points: Group by (Date + Exercise)
        Map<String, List<ExerciseSet>> groupedByDateAndExercise = new TreeMap<>();
        for (ExerciseSet set : periodSets) {
            if (Boolean.TRUE.equals(set.getIsWarmup())) continue;
            LocalDate date = set.getWorkoutExercise().getWorkoutSession().getSessionDate();
            String exerciseName = set.getWorkoutExercise().getExercise().getName();
            String key = date.toString() + "___" + exerciseName;
            groupedByDateAndExercise.computeIfAbsent(key, k -> new ArrayList<>()).add(set);
        }

        List<GrowthDataPointDto> timeline = new ArrayList<>();
        int totalSets = 0;
        int totalReps = 0;
        double totalVolume = 0.0;
        Set<LocalDate> workoutDates = new HashSet<>();

        for (Map.Entry<String, List<ExerciseSet>> entry : groupedByDateAndExercise.entrySet()) {
            List<ExerciseSet> sets = entry.getValue();
            if (sets.isEmpty()) continue;

            LocalDate date = sets.get(0).getWorkoutExercise().getWorkoutSession().getSessionDate();
            workoutDates.add(date);
            String exerciseName = sets.get(0).getWorkoutExercise().getExercise().getName();
            MuscleGroup mGroup = sets.get(0).getWorkoutExercise().getExercise().getMuscleGroup();

            double maxWeight = 0.0;
            int totalRepsForExercise = 0;
            double volume = 0.0;
            double max1RM = 0.0;
            int bestRepsAtMaxWeight = 0;

            for (ExerciseSet set : sets) {
                totalSets++;
                totalReps += set.getReps();
                double setVol = set.getWeightKg() * set.getReps();
                totalVolume += setVol;

                totalRepsForExercise += set.getReps();
                volume += setVol;

                if (set.getWeightKg() > maxWeight) {
                    maxWeight = set.getWeightKg();
                    bestRepsAtMaxWeight = set.getReps();
                } else if (Math.abs(set.getWeightKg() - maxWeight) < 0.001 && set.getReps() > bestRepsAtMaxWeight) {
                    bestRepsAtMaxWeight = set.getReps();
                }

                // Epley formula: 1RM = Weight * (1 + Reps / 30.0)
                double estimated1RM = set.getWeightKg() * (1.0 + (set.getReps() / 30.0));
                if (estimated1RM > max1RM) {
                    max1RM = estimated1RM;
                }
            }

            timeline.add(new GrowthDataPointDto(
                    date,
                    exerciseName,
                    mGroup,
                    Math.round(maxWeight * 10.0) / 10.0,
                    totalRepsForExercise,
                    Math.round(volume * 10.0) / 10.0,
                    Math.round(max1RM * 10.0) / 10.0,
                    sets.size(),
                    bestRepsAtMaxWeight
            ));
        }

        // Sort timeline chronologically
        timeline.sort(Comparator.comparing(GrowthDataPointDto::getDate));
        response.setTimeline(timeline);
        response.setTotalWorkouts(workoutDates.size());
        response.setTotalSets(totalSets);
        response.setTotalReps(totalReps);
        response.setTotalVolumeKg(Math.round(totalVolume * 10.0) / 10.0);

        // Build Muscle Stats across the period
        Map<MuscleGroup, List<ExerciseSet>> setsByMuscle = periodSets.stream()
                .filter(s -> !Boolean.TRUE.equals(s.getIsWarmup()))
                .collect(Collectors.groupingBy(s -> s.getWorkoutExercise().getExercise().getMuscleGroup()));

        List<MuscleStatsDto> muscleStats = new ArrayList<>();
        for (MuscleGroup mg : MuscleGroup.values()) {
            if (mg == MuscleGroup.FULL_BODY) continue;
            List<ExerciseSet> mgSets = setsByMuscle.getOrDefault(mg, Collections.emptyList());

            MuscleStatsDto stats = new MuscleStatsDto(mg, mg.getDisplayName());
            stats.setTotalSets(mgSets.size());

            double vol = 0.0;
            double maxW = 0.0;
            Set<LocalDate> mgDates = new HashSet<>();
            Map<String, Integer> exerciseCounts = new HashMap<>();

            for (ExerciseSet s : mgSets) {
                vol += (s.getWeightKg() * s.getReps());
                if (s.getWeightKg() > maxW) maxW = s.getWeightKg();
                mgDates.add(s.getWorkoutExercise().getWorkoutSession().getSessionDate());
                String eName = s.getWorkoutExercise().getExercise().getName();
                exerciseCounts.put(eName, exerciseCounts.getOrDefault(eName, 0) + 1);
            }

            stats.setTotalVolumeKg(Math.round(vol * 10.0) / 10.0);
            stats.setMaxWeightKg(Math.round(maxW * 10.0) / 10.0);
            stats.setWorkoutsCount(mgDates.size());

            String topEx = exerciseCounts.entrySet().stream()
                    .max(Map.Entry.comparingByValue())
                    .map(Map.Entry::getKey)
                    .orElse("None");
            stats.setTopExercise(topEx);

            muscleStats.add(stats);
        }
        response.setMuscleStats(muscleStats);

        // Build Personal Records (PRs) from all-time data
        Map<String, List<ExerciseSet>> allSetsByExercise = allTimeSets.stream()
                .filter(s -> !Boolean.TRUE.equals(s.getIsWarmup()))
                .collect(Collectors.groupingBy(s -> s.getWorkoutExercise().getExercise().getName()));

        List<PersonalRecordDto> prs = new ArrayList<>();
        for (Map.Entry<String, List<ExerciseSet>> entry : allSetsByExercise.entrySet()) {
            String exName = entry.getKey();
            List<ExerciseSet> exSets = entry.getValue();
            if (exSets.isEmpty()) continue;

            MuscleGroup mg = exSets.get(0).getWorkoutExercise().getExercise().getMuscleGroup();
            ExerciseSet maxWeightSet = exSets.stream()
                    .max(Comparator.comparingDouble(ExerciseSet::getWeightKg))
                    .orElse(exSets.get(0));

            double maxVol = 0.0;
            Map<LocalDate, Double> sessionVolumes = new HashMap<>();
            for (ExerciseSet s : exSets) {
                LocalDate d = s.getWorkoutExercise().getWorkoutSession().getSessionDate();
                sessionVolumes.put(d, sessionVolumes.getOrDefault(d, 0.0) + (s.getWeightKg() * s.getReps()));
            }
            maxVol = sessionVolumes.values().stream().max(Double::compareTo).orElse(0.0);

            prs.add(new PersonalRecordDto(
                    exName,
                    mg,
                    Math.round(maxWeightSet.getWeightKg() * 10.0) / 10.0,
                    maxWeightSet.getReps(),
                    Math.round(maxVol * 10.0) / 10.0,
                    maxWeightSet.getWorkoutExercise().getWorkoutSession().getSessionDate()
            ));
        }
        prs.sort((a, b) -> Double.compare(b.getMaxWeightKg(), a.getMaxWeightKg()));
        response.setPersonalRecords(prs);

        return response;
    }
}
