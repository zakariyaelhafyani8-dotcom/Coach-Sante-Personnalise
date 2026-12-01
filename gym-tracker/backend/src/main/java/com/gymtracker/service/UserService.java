package com.gymtracker.service;

import com.gymtracker.dto.UserProfileDto;
import com.gymtracker.model.User;
import com.gymtracker.profile.HealthProfile;
import com.gymtracker.profile.HealthProfileRepository;
import com.gymtracker.profile.ProfileService;
import com.gymtracker.repository.UserRepository;
import com.gymtracker.repository.WorkoutSessionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final WorkoutSessionRepository workoutSessionRepository;
    private final HealthProfileRepository healthProfileRepository;

    public UserService(UserRepository userRepository,
                       WorkoutSessionRepository workoutSessionRepository,
                       HealthProfileRepository healthProfileRepository) {
        this.userRepository = userRepository;
        this.workoutSessionRepository = workoutSessionRepository;
        this.healthProfileRepository = healthProfileRepository;
    }

    public User getUserByEmail(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("User not found with email: " + email));
    }

    @Transactional(readOnly = true)
    public UserProfileDto getProfile(String email) {
        User user = getUserByEmail(email);
        return mapToDto(user);
    }

    @Transactional
    public UserProfileDto updateProfile(String email, UserProfileDto dto) {
        User user = getUserByEmail(email);

        if (dto.getFullName() != null && !dto.getFullName().isBlank()) {
            user.setFullName(dto.getFullName().trim());
        }
        if (dto.getAge() != null) user.setAge(dto.getAge());
        if (dto.getGender() != null) user.setGender(dto.getGender());
        if (dto.getHeightCm() != null) user.setHeightCm(dto.getHeightCm());
        if (dto.getWeightKg() != null) user.setWeightKg(dto.getWeightKg());
        if (dto.getTargetWeightKg() != null) user.setTargetWeightKg(dto.getTargetWeightKg());
        if (dto.getFitnessGoal() != null) user.setFitnessGoal(dto.getFitnessGoal());
        if (dto.getExperienceLevel() != null) user.setExperienceLevel(dto.getExperienceLevel());

        User updated = userRepository.save(user);
        HealthProfile hp = healthProfileRepository.findByUserId(updated.getId()).orElseGet(() -> {
            HealthProfile created = new HealthProfile();
            created.setUser(updated);
            return created;
        });
        hp.setAge(updated.getAge());
        hp.setGender(updated.getGender());
        hp.setHeightCm(updated.getHeightCm());
        hp.setWeightKg(updated.getWeightKg());
        hp.setTargetWeightKg(updated.getTargetWeightKg());
        hp.setFitnessGoal(updated.getFitnessGoal());
        hp.setExperienceLevel(updated.getExperienceLevel());
        healthProfileRepository.save(hp);

        return mapToDto(updated);
    }

    private UserProfileDto mapToDto(User user) {
        UserProfileDto dto = new UserProfileDto();
        dto.setId(user.getId());
        dto.setEmail(user.getEmail());
        dto.setFullName(user.getFullName());
        dto.setAge(user.getAge());
        dto.setGender(user.getGender());
        dto.setHeightCm(user.getHeightCm());
        dto.setWeightKg(user.getWeightKg());
        dto.setTargetWeightKg(user.getTargetWeightKg());
        dto.setFitnessGoal(user.getFitnessGoal());
        dto.setExperienceLevel(user.getExperienceLevel());
        dto.setMemberSince(user.getCreatedAt());

        Double bmi = ProfileService.calculateBmi(user.getHeightCm(), user.getWeightKg());
        if (bmi != null) {
            dto.setBmi(bmi);
            dto.setBmiCategory(ProfileService.mapBmiCategoryLabel(bmi));
        }

        long count = workoutSessionRepository.findByUserIdOrderBySessionDateDesc(user.getId()).size();
        dto.setTotalWorkouts(count);

        return dto;
    }
}
