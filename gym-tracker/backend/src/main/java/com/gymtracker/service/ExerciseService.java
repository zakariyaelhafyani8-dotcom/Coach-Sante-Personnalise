package com.gymtracker.service;

import com.gymtracker.dto.ExerciseDto;
import com.gymtracker.model.Equipment;
import com.gymtracker.model.Exercise;
import com.gymtracker.model.MuscleGroup;
import com.gymtracker.model.User;
import com.gymtracker.repository.ExerciseRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ExerciseService {

    private final ExerciseRepository exerciseRepository;

    public ExerciseService(ExerciseRepository exerciseRepository) {
        this.exerciseRepository = exerciseRepository;
    }

    @Transactional(readOnly = true)
    public List<ExerciseDto> getExercises(User user, MuscleGroup muscleGroup, String search) {
        List<Exercise> exercises;
        Long userId = user != null ? user.getId() : -1L;

        if (search != null && !search.isBlank()) {
            exercises = exerciseRepository.searchExercises(userId, search.trim());
        } else if (muscleGroup != null) {
            exercises = exerciseRepository.findByMuscleGroupForUser(userId, muscleGroup);
        } else {
            exercises = exerciseRepository.findAllAvailableForUser(userId);
        }

        return exercises.stream().map(this::mapToDto).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public ExerciseDto getExerciseById(Long id) {
        Exercise exercise = exerciseRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Exercise not found with id: " + id));
        return mapToDto(exercise);
    }

    @Transactional(readOnly = true)
    public Exercise getAccessibleExercise(User user, Long exerciseId) {
        Exercise exercise = exerciseRepository.findById(exerciseId)
                .orElseThrow(() -> new IllegalArgumentException("Exercise not found with id: " + exerciseId));
        if (exercise.getUser() != null && (user == null || !exercise.getUser().getId().equals(user.getId()))) {
            throw new SecurityException("Unauthorized access to exercise");
        }
        return exercise;
    }

    @Transactional
    public ExerciseDto createCustomExercise(User user, ExerciseDto dto) {
        Exercise exercise = new Exercise();
        exercise.setName(dto.getName().trim());
        exercise.setMuscleGroup(dto.getMuscleGroup());
        exercise.setSecondaryMuscle(dto.getSecondaryMuscle());
        exercise.setEquipment(dto.getEquipment());
        exercise.setDescription(dto.getDescription());
        exercise.setInstructions(dto.getInstructions());
        exercise.setImageUrl(dto.getImageUrl());
        exercise.setLevel(dto.getLevel());
        exercise.setCategory(dto.getCategory());
        exercise.setIsCustom(true);
        exercise.setUser(user);

        Exercise saved = exerciseRepository.save(exercise);
        return mapToDto(saved);
    }

    @Transactional
    public Exercise resolveOrImportExternalExercise(String externalId, String name, String description, String imageUrl) {
        return resolveOrImportExternalExercise(externalId, name, description, imageUrl, null, null, null);
    }

    @Transactional
    public Exercise resolveOrImportExternalExercise(String externalId, String name, String description, String imageUrl,
                                                    MuscleGroup muscleGroup, Equipment equipment, String level) {
        if (externalId != null && !externalId.isBlank()) {
            var byExt = exerciseRepository.findByExternalId(externalId);
            if (byExt.isPresent()) {
                return byExt.get();
            }
        }
        if (name != null && !name.isBlank()) {
            var byName = exerciseRepository.findFirstByNameIgnoreCase(name.trim());
            if (byName.isPresent()) {
                return byName.get();
            }
        }
        Exercise exercise = new Exercise();
        exercise.setExternalId(externalId);
        exercise.setName(name != null ? name.trim() : "AI Recommended Exercise");
        exercise.setMuscleGroup(muscleGroup != null ? muscleGroup : MuscleGroup.FULL_BODY);
        exercise.setEquipment(equipment != null ? equipment : Equipment.OTHER);
        exercise.setDescription(description);
        exercise.setImageUrl(imageUrl);
        exercise.setLevel(level);
        exercise.setSource("AI_RECOMMENDED");
        exercise.setIsCustom(false);
        exercise.setUpdatedAt(LocalDateTime.now());
        return exerciseRepository.save(exercise);
    }

    public ExerciseDto mapToDto(Exercise e) {
        ExerciseDto dto = new ExerciseDto(
                e.getId(),
                e.getName(),
                e.getMuscleGroup(),
                e.getSecondaryMuscle(),
                e.getEquipment(),
                e.getDescription(),
                e.getInstructions(),
                e.getIsCustom()
        );
        dto.setExternalId(e.getExternalId());
        dto.setImageUrl(e.getImageUrl());
        dto.setLevel(e.getLevel());
        dto.setCategory(e.getCategory());
        return dto;
    }
}
