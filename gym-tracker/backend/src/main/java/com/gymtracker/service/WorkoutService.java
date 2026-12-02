package com.gymtracker.service;

import com.gymtracker.dto.ExerciseSetDto;
import com.gymtracker.dto.WorkoutExerciseDto;
import com.gymtracker.dto.WorkoutSessionDto;
import com.gymtracker.model.Exercise;
import com.gymtracker.model.ExerciseSet;
import com.gymtracker.model.User;
import com.gymtracker.model.WorkoutExercise;
import com.gymtracker.model.WorkoutSession;
import com.gymtracker.repository.ExerciseRepository;
import com.gymtracker.repository.WorkoutSessionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class WorkoutService {

    private final WorkoutSessionRepository workoutSessionRepository;
    private final ExerciseRepository exerciseRepository;

    public WorkoutService(WorkoutSessionRepository workoutSessionRepository,
                          ExerciseRepository exerciseRepository) {
        this.workoutSessionRepository = workoutSessionRepository;
        this.exerciseRepository = exerciseRepository;
    }

    @Transactional(readOnly = true)
    public List<WorkoutSessionDto> getUserWorkouts(User user) {
        return workoutSessionRepository.findByUserIdOrderBySessionDateDesc(user.getId())
                .stream()
                .map(this::mapToDto)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public WorkoutSessionDto getWorkoutById(Long id, User user) {
        WorkoutSession session = workoutSessionRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Workout session not found"));

        if (!session.getUser().getId().equals(user.getId())) {
            throw new SecurityException("Unauthorized access to workout session");
        }

        return mapToDto(session);
    }

    @Transactional
    public WorkoutSessionDto saveWorkout(User user, WorkoutSessionDto dto) {
        WorkoutSession session;
        if (dto.getId() != null) {
            session = workoutSessionRepository.findById(dto.getId())
                    .orElseThrow(() -> new IllegalArgumentException("Workout not found"));
            if (!session.getUser().getId().equals(user.getId())) {
                throw new SecurityException("Unauthorized access to workout session");
            }
            session.getWorkoutExercises().clear();
        } else {
            session = new WorkoutSession();
            session.setUser(user);
        }

        session.setSessionDate(dto.getSessionDate());
        session.setTitle(dto.getTitle());
        session.setNotes(dto.getNotes());
        session.setDurationMinutes(dto.getDurationMinutes());
        session.setProgramVersionId(dto.getProgramVersionId());
        session.setProgramDayId(dto.getProgramDayId());
        session.setWeekIndex(dto.getWeekIndex());

        if (dto.getExercises() != null) {
            int orderIndex = 0;
            for (WorkoutExerciseDto weDto : dto.getExercises()) {
                Exercise exercise = exerciseRepository.findById(weDto.getExerciseId())
                        .orElseThrow(() -> new IllegalArgumentException("Exercise not found: " + weDto.getExerciseId()));

                WorkoutExercise we = new WorkoutExercise();
                we.setExercise(exercise);
                we.setOrderIndex(orderIndex++);
                we.setNotes(weDto.getNotes());

                if (weDto.getSets() != null) {
                    int setNumber = 1;
                    for (ExerciseSetDto sDto : weDto.getSets()) {
                        ExerciseSet set = new ExerciseSet();
                        set.setSetNumber(setNumber++);
                        set.setWeightKg(sDto.getWeightKg());
                        set.setReps(sDto.getReps());
                        set.setRpe(sDto.getRpe());
                        set.setIsWarmup(sDto.getIsWarmup() != null ? sDto.getIsWarmup() : false);
                        we.addExerciseSet(set);
                    }
                }
                session.addWorkoutExercise(we);
            }
        }

        WorkoutSession saved = workoutSessionRepository.save(session);
        return mapToDto(saved);
    }

    @Transactional
    public void deleteWorkout(Long id, User user) {
        WorkoutSession session = workoutSessionRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Workout session not found"));

        if (!session.getUser().getId().equals(user.getId())) {
            throw new SecurityException("Unauthorized access to workout session");
        }

        workoutSessionRepository.delete(session);
    }

    public WorkoutSessionDto mapToDto(WorkoutSession session) {
        WorkoutSessionDto dto = new WorkoutSessionDto();
        dto.setId(session.getId());
        dto.setSessionDate(session.getSessionDate());
        dto.setTitle(session.getTitle());
        dto.setNotes(session.getNotes());
        dto.setDurationMinutes(session.getDurationMinutes());
        dto.setProgramVersionId(session.getProgramVersionId());
        dto.setProgramDayId(session.getProgramDayId());
        dto.setWeekIndex(session.getWeekIndex());

        int totalSets = 0;
        int totalReps = 0;
        double totalVolume = 0.0;

        List<WorkoutExerciseDto> exerciseDtos = new ArrayList<>();
        for (WorkoutExercise we : session.getWorkoutExercises()) {
            WorkoutExerciseDto weDto = new WorkoutExerciseDto();
            weDto.setId(we.getId());
            weDto.setExerciseId(we.getExercise().getId());
            weDto.setExerciseName(we.getExercise().getName());
            weDto.setMuscleGroup(we.getExercise().getMuscleGroup());
            weDto.setEquipment(we.getExercise().getEquipment());
            weDto.setOrderIndex(we.getOrderIndex());
            weDto.setNotes(we.getNotes());

            List<ExerciseSetDto> setDtos = new ArrayList<>();
            for (ExerciseSet set : we.getExerciseSets()) {
                ExerciseSetDto sDto = new ExerciseSetDto(
                        set.getId(),
                        set.getSetNumber(),
                        set.getWeightKg(),
                        set.getReps(),
                        set.getRpe(),
                        set.getIsWarmup()
                );
                setDtos.add(sDto);

                if (!Boolean.TRUE.equals(set.getIsWarmup())) {
                    totalSets++;
                    totalReps += set.getReps();
                    totalVolume += (set.getWeightKg() * set.getReps());
                }
            }
            weDto.setSets(setDtos);
            exerciseDtos.add(weDto);
        }

        dto.setExercises(exerciseDtos);
        dto.setTotalSets(totalSets);
        dto.setTotalReps(totalReps);
        dto.setTotalVolumeKg(Math.round(totalVolume * 100.0) / 100.0);

        return dto;
    }
}
