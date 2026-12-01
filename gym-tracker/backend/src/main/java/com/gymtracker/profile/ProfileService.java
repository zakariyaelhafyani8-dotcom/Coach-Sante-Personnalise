package com.gymtracker.profile;

import com.gymtracker.lifestyle.LifestyleRecord;
import com.gymtracker.lifestyle.LifestyleRecordRepository;
import com.gymtracker.model.Role;
import com.gymtracker.model.User;
import com.gymtracker.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ProfileService {

    private final HealthProfileRepository healthProfileRepository;
    private final UserGoalRepository userGoalRepository;
    private final UserRepository userRepository;
    private final LifestyleRecordRepository lifestyleRecordRepository;

    public ProfileService(HealthProfileRepository healthProfileRepository,
                          UserGoalRepository userGoalRepository,
                          UserRepository userRepository,
                          LifestyleRecordRepository lifestyleRecordRepository) {
        this.healthProfileRepository = healthProfileRepository;
        this.userGoalRepository = userGoalRepository;
        this.userRepository = userRepository;
        this.lifestyleRecordRepository = lifestyleRecordRepository;
    }

    @Transactional
    public HealthProfile getOrCreateProfile(User user) {
        return healthProfileRepository.findByUserId(user.getId()).orElseGet(() -> {
            HealthProfile hp = new HealthProfile();
            hp.setUser(user);
            hp.setAge(user.getAge());
            hp.setGender(user.getGender());
            hp.setHeightCm(user.getHeightCm());
            hp.setWeightKg(user.getWeightKg());
            hp.setTargetWeightKg(user.getTargetWeightKg());
            hp.setFitnessGoal(user.getFitnessGoal());
            hp.setExperienceLevel(user.getExperienceLevel());
            hp.setPhysicalActivityScore(50);
            return healthProfileRepository.save(hp);
        });
    }

    @Transactional
    public HealthProfileDto getMyProfile(User user) {
        return toDto(user, getOrCreateProfile(user));
    }

    @Transactional
    public HealthProfileDto updateMyProfile(User user, HealthProfileDto dto) {
        HealthProfile hp = getOrCreateProfile(user);

        if (dto.getFullName() != null && !dto.getFullName().isBlank()) {
            user.setFullName(dto.getFullName().trim());
        }
        if (dto.getAge() != null) { user.setAge(dto.getAge()); hp.setAge(dto.getAge()); }
        if (dto.getGender() != null) { user.setGender(dto.getGender()); hp.setGender(dto.getGender()); }
        if (dto.getHeightCm() != null) { user.setHeightCm(dto.getHeightCm()); hp.setHeightCm(dto.getHeightCm()); }
        if (dto.getWeightKg() != null) { user.setWeightKg(dto.getWeightKg()); hp.setWeightKg(dto.getWeightKg()); }
        if (dto.getTargetWeightKg() != null) { user.setTargetWeightKg(dto.getTargetWeightKg()); hp.setTargetWeightKg(dto.getTargetWeightKg()); }
        if (dto.getFitnessGoal() != null) { user.setFitnessGoal(dto.getFitnessGoal()); hp.setFitnessGoal(dto.getFitnessGoal()); }
        if (dto.getExperienceLevel() != null) { user.setExperienceLevel(dto.getExperienceLevel()); hp.setExperienceLevel(dto.getExperienceLevel()); }

        if (dto.getActivityLevel() != null) hp.setActivityLevel(dto.getActivityLevel());
        if (dto.getPhysicalActivityScore() != null) hp.setPhysicalActivityScore(dto.getPhysicalActivityScore());
        if (dto.getDietaryPreference() != null) hp.setDietaryPreference(dto.getDietaryPreference());
        if (dto.getSleepGoalHours() != null) hp.setSleepGoalHours(dto.getSleepGoalHours());
        if (dto.getRestingHeartRate() != null) hp.setRestingHeartRate(dto.getRestingHeartRate());
        if (dto.getSleepDisorder() != null) hp.setSleepDisorder(dto.getSleepDisorder());
        if (dto.getOccupation() != null) hp.setOccupation(dto.getOccupation());

        userRepository.save(user);
        HealthProfile saved = healthProfileRepository.save(hp);
        return toDto(user, saved);
    }

    @Transactional(readOnly = true)
    public UserSummaryDto getUserSummary(User user) {
        List<String> roles = user.getRoles().isEmpty()
                ? List.of("ROLE_USER")
                : user.getRoles().stream().map(Role::getName).toList();
        return new UserSummaryDto(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.getEnabled(),
                roles,
                user.getCreatedAt()
        );
    }

    @Transactional(readOnly = true)
    public List<UserSummaryDto> getAllUsers() {
        return userRepository.findAll().stream()
                .map(this::getUserSummary)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<UserGoalDto> getGoals(User user) {
        return userGoalRepository.findByUserIdOrderByCreatedAtDesc(user.getId())
                .stream()
                .map(this::toGoalDto)
                .toList();
    }

    @Transactional
    public UserGoalDto createGoal(User user, UserGoalDto dto) {
        UserGoal goal = new UserGoal();
        goal.setUser(user);
        applyGoalFields(goal, dto);
        return toGoalDto(userGoalRepository.save(goal));
    }

    @Transactional
    public UserGoalDto updateGoal(User user, Long goalId, UserGoalDto dto) {
        UserGoal goal = userGoalRepository.findById(goalId)
                .orElseThrow(() -> new IllegalArgumentException("Goal not found: " + goalId));
        if (!goal.getUser().getId().equals(user.getId())) {
            throw new SecurityException("Unauthorized access to goal");
        }
        applyGoalFields(goal, dto);
        return toGoalDto(userGoalRepository.save(goal));
    }

    @Transactional
    public void deleteGoal(User user, Long goalId) {
        UserGoal goal = userGoalRepository.findById(goalId)
                .orElseThrow(() -> new IllegalArgumentException("Goal not found: " + goalId));
        if (!goal.getUser().getId().equals(user.getId())) {
            throw new SecurityException("Unauthorized access to goal");
        }
        userGoalRepository.delete(goal);
    }

    /**
     * Build the dynamic profile dictionary expected by the 4 Python ML FastAPI services.
     */
    @Transactional(readOnly = true)
    public Map<String, Object> buildMlProfileMap(User user) {
        HealthProfile hp = healthProfileRepository.findByUserId(user.getId()).orElse(null);
        LifestyleRecord latestLifestyle = lifestyleRecordRepository
                .findFirstByUserIdOrderByRecordedDateDescCreatedAtDesc(user.getId())
                .orElse(null);

        Map<String, Object> ml = new LinkedHashMap<>();
        Integer age = hp != null && hp.getAge() != null ? hp.getAge() : user.getAge();
        String gender = hp != null && hp.getGender() != null ? hp.getGender() : user.getGender();
        Double heightCm = hp != null && hp.getHeightCm() != null ? hp.getHeightCm() : user.getHeightCm();
        Double weightKg = hp != null && hp.getWeightKg() != null ? hp.getWeightKg() : user.getWeightKg();

        if (age != null) ml.put("age", age);
        if (gender != null) ml.put("gender", gender);

        Double bmi = calculateBmi(heightCm, weightKg);
        if (bmi != null) {
            ml.put("bmi_category", mapBmiCategoryForMl(bmi));
        }

        Integer activityScore = latestLifestyle != null && latestLifestyle.getPhysicalActivityLevel() != null
                ? latestLifestyle.getPhysicalActivityLevel()
                : resolveActivityScore(hp);
        if (activityScore != null) ml.put("physical_activity_level", activityScore);

        if (latestLifestyle != null) {
            if (latestLifestyle.getSleepDuration() != null) ml.put("sleep_duration", latestLifestyle.getSleepDuration());
            if (latestLifestyle.getQualityOfSleep() != null) ml.put("quality_of_sleep", latestLifestyle.getQualityOfSleep());
            if (latestLifestyle.getStressLevel() != null) ml.put("stress_level", latestLifestyle.getStressLevel());
            if (latestLifestyle.getHeartRate() != null) ml.put("heart_rate", latestLifestyle.getHeartRate());
            if (latestLifestyle.getDailySteps() != null) ml.put("daily_steps", latestLifestyle.getDailySteps());
        } else if (hp != null) {
            if (hp.getSleepGoalHours() != null) ml.put("sleep_duration", hp.getSleepGoalHours());
            if (hp.getRestingHeartRate() != null) ml.put("heart_rate", hp.getRestingHeartRate());
        }

        if (hp != null && hp.getSleepDisorder() != null && !hp.getSleepDisorder().isBlank()
                && !"NONE".equalsIgnoreCase(hp.getSleepDisorder())) {
            ml.put("sleep_disorder", hp.getSleepDisorder());
        }
        return ml;
    }

    public static Double calculateBmi(Double heightCm, Double weightKg) {
        if (heightCm == null || heightCm <= 0 || weightKg == null || weightKg <= 0) {
            return null;
        }
        double meters = heightCm / 100.0;
        return Math.round((weightKg / (meters * meters)) * 10.0) / 10.0;
    }

    public static String mapBmiCategoryLabel(Double bmi) {
        if (bmi == null) return null;
        if (bmi < 18.5) return "Underweight";
        if (bmi < 25.0) return "Normal weight";
        if (bmi < 30.0) return "Overweight";
        return "Obese";
    }

    private static String mapBmiCategoryForMl(Double bmi) {
        if (bmi < 18.5) return "Underweight";
        if (bmi < 25.0) return "Normal";
        if (bmi < 30.0) return "Overweight";
        return "Obese";
    }

    private static Integer resolveActivityScore(HealthProfile hp) {
        if (hp == null) return 50;
        if (hp.getPhysicalActivityScore() != null) return hp.getPhysicalActivityScore();
        if (hp.getActivityLevel() == null) return 50;
        return switch (hp.getActivityLevel().toUpperCase()) {
            case "SEDENTARY", "LOW" -> 30;
            case "MODERATE" -> 60;
            case "ACTIVE", "HIGH" -> 85;
            default -> 50;
        };
    }

    private void applyGoalFields(UserGoal goal, UserGoalDto dto) {
        goal.setGoalType(dto.getGoalType().trim().toUpperCase());
        goal.setTargetWeightKg(dto.getTargetWeightKg());
        goal.setDailyCalorieTarget(dto.getDailyCalorieTarget());
        goal.setDailyProteinG(dto.getDailyProteinG());
        goal.setWeeklyWorkoutTarget(dto.getWeeklyWorkoutTarget());
        goal.setActive(dto.getActive() != null ? dto.getActive() : true);
        goal.setNotes(dto.getNotes());
    }

    private UserGoalDto toGoalDto(UserGoal g) {
        UserGoalDto dto = new UserGoalDto();
        dto.setId(g.getId());
        dto.setGoalType(g.getGoalType());
        dto.setTargetWeightKg(g.getTargetWeightKg());
        dto.setDailyCalorieTarget(g.getDailyCalorieTarget());
        dto.setDailyProteinG(g.getDailyProteinG());
        dto.setWeeklyWorkoutTarget(g.getWeeklyWorkoutTarget());
        dto.setActive(g.getActive());
        dto.setNotes(g.getNotes());
        dto.setCreatedAt(g.getCreatedAt());
        return dto;
    }

    private HealthProfileDto toDto(User user, HealthProfile hp) {
        HealthProfileDto dto = new HealthProfileDto();
        dto.setId(hp.getId());
        dto.setUserId(user.getId());
        dto.setEmail(user.getEmail());
        dto.setFullName(user.getFullName());
        dto.setAge(hp.getAge() != null ? hp.getAge() : user.getAge());
        dto.setGender(hp.getGender() != null ? hp.getGender() : user.getGender());
        dto.setHeightCm(hp.getHeightCm() != null ? hp.getHeightCm() : user.getHeightCm());
        dto.setWeightKg(hp.getWeightKg() != null ? hp.getWeightKg() : user.getWeightKg());
        dto.setTargetWeightKg(hp.getTargetWeightKg() != null ? hp.getTargetWeightKg() : user.getTargetWeightKg());
        dto.setFitnessGoal(hp.getFitnessGoal() != null ? hp.getFitnessGoal() : user.getFitnessGoal());
        dto.setExperienceLevel(hp.getExperienceLevel() != null ? hp.getExperienceLevel() : user.getExperienceLevel());
        dto.setActivityLevel(hp.getActivityLevel());
        dto.setPhysicalActivityScore(hp.getPhysicalActivityScore());
        dto.setDietaryPreference(hp.getDietaryPreference());
        dto.setSleepGoalHours(hp.getSleepGoalHours());
        dto.setRestingHeartRate(hp.getRestingHeartRate());
        dto.setSleepDisorder(hp.getSleepDisorder());
        dto.setOccupation(hp.getOccupation());
        Double bmi = calculateBmi(dto.getHeightCm(), dto.getWeightKg());
        dto.setBmi(bmi);
        dto.setBmiCategory(mapBmiCategoryLabel(bmi));
        dto.setUpdatedAt(hp.getUpdatedAt());
        return dto;
    }
}
