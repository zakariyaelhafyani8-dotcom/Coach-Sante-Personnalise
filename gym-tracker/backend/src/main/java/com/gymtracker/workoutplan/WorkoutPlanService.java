package com.gymtracker.workoutplan;

import com.gymtracker.ai.AiDtos;
import com.gymtracker.ai.AiOrchestrationService;
import com.gymtracker.model.Exercise;
import com.gymtracker.model.User;
import com.gymtracker.repository.ExerciseRepository;
import com.gymtracker.service.ExerciseService;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class WorkoutPlanService {

    private final WorkoutPlanRepository workoutPlanRepository;
    private final ExerciseRepository exerciseRepository;
    private final ExerciseService exerciseService;
    private final AiOrchestrationService aiOrchestrationService;

    public WorkoutPlanService(WorkoutPlanRepository workoutPlanRepository,
                              ExerciseRepository exerciseRepository,
                              ExerciseService exerciseService,
                              AiOrchestrationService aiOrchestrationService) {
        this.workoutPlanRepository = workoutPlanRepository;
        this.exerciseRepository = exerciseRepository;
        this.exerciseService = exerciseService;
        this.aiOrchestrationService = aiOrchestrationService;
    }

    @Transactional(readOnly = true)
    public List<WorkoutPlanDto> getPlans(User user) {
        return workoutPlanRepository.findByUserIdOrderByCreatedAtDesc(user.getId())
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public WorkoutPlanDto getPlanById(User user, Long id) {
        WorkoutPlan plan = workoutPlanRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Workout plan not found: " + id));
        if (!plan.getUser().getId().equals(user.getId())) {
            throw new SecurityException("Unauthorized access to workout plan");
        }
        return toDto(plan);
    }

    @Transactional
    public WorkoutPlanDto createPlan(User user, WorkoutPlanDto dto) {
        WorkoutPlan plan = new WorkoutPlan();
        plan.setUser(user);
        plan.setTitle(dto.getTitle().trim());
        plan.setDescription(dto.getDescription());
        plan.setGoal(dto.getGoal());
        plan.setDifficultyLevel(dto.getDifficultyLevel());
        plan.setDurationMinutes(dto.getDurationMinutes());
        plan.setFrequencyPerWeek(dto.getFrequencyPerWeek());
        plan.setSource(dto.getSource() != null ? dto.getSource() : "MANUAL");

        if (dto.getExercises() != null) {
            int order = 0;
            for (WorkoutPlanExerciseDto eDto : dto.getExercises()) {
                WorkoutPlanExercise item = new WorkoutPlanExercise();
                if (eDto.getExerciseId() != null) {
                    exerciseRepository.findById(eDto.getExerciseId()).ifPresent(item::setExercise);
                }
                item.setExternalExerciseId(eDto.getExternalExerciseId());
                item.setExerciseName(eDto.getExerciseName());
                item.setOrderIndex(eDto.getOrderIndex() != null ? eDto.getOrderIndex() : order++);
                item.setTargetSets(eDto.getTargetSets() != null ? eDto.getTargetSets() : 3);
                item.setTargetReps(eDto.getTargetReps() != null ? eDto.getTargetReps() : "8-12");
                item.setRestSeconds(eDto.getRestSeconds() != null ? eDto.getRestSeconds() : 90);
                item.setNotes(eDto.getNotes());
                plan.addExercise(item);
            }
        }
        return toDto(workoutPlanRepository.save(plan));
    }

    @Transactional
    public WorkoutPlanDto generatePlanWithAi(User user, GenerateWorkoutRequestDto req) {
        String prompt = req.getPrompt() != null && !req.getPrompt().isBlank()
                ? req.getPrompt().trim()
                : buildDefaultPrompt(user, req);

        AiDtos.CoachRequest coachReq = new AiDtos.CoachRequest();
        coachReq.setMessage(prompt);
        coachReq.setTopN(req.getExerciseCount() != null ? req.getExerciseCount() : 5);
        coachReq.setLambda(0.7);

        AiDtos.CoachResponseDto coachResp = aiOrchestrationService.coach(user, coachReq);

        WorkoutPlan plan = new WorkoutPlan();
        plan.setUser(user);
        plan.setTitle(req.getTitle() != null && !req.getTitle().isBlank()
                ? req.getTitle().trim()
                : "AI Program: " + (coachResp.parsed().getIntent() != null ? coachResp.parsed().getIntent().replace('_', ' ') : "Custom"));
        plan.setDescription(coachResp.reply());
        plan.setGoal(coachResp.parsed().getGoals() != null && !coachResp.parsed().getGoals().isEmpty()
                ? coachResp.parsed().getGoals().get(0)
                : user.getFitnessGoal());
        plan.setDifficultyLevel(coachResp.parsed().getLevel() != null
                ? coachResp.parsed().getLevel()
                : user.getExperienceLevel());
        plan.setDurationMinutes(coachResp.parsed().getDurationMinutes() != null
                ? coachResp.parsed().getDurationMinutes()
                : 45);
        plan.setFrequencyPerWeek(req.getFrequencyPerWeek() != null ? req.getFrequencyPerWeek() : 3);
        plan.setSource("AI_GENERATED");

        int order = 0;
        for (AiDtos.ExerciseRecItemDto rec : coachResp.recommendations()) {
            Exercise resolved = exerciseService.resolveOrImportExternalExercise(
                    rec.getExerciseId(), rec.getName(), rec.getDescription(), rec.getImageUrl()
            );
            WorkoutPlanExercise item = new WorkoutPlanExercise();
            item.setExercise(resolved);
            item.setExternalExerciseId(rec.getExerciseId());
            item.setExerciseName(rec.getName());
            item.setOrderIndex(order++);
            item.setTargetSets(3);
            item.setTargetReps("10-12");
            item.setRestSeconds(90);
            item.setNotes(rec.getMatched());
            plan.addExercise(item);
        }

        return toDto(workoutPlanRepository.save(plan));
    }

    @Transactional
    public void deletePlan(User user, Long id) {
        WorkoutPlan plan = workoutPlanRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Workout plan not found: " + id));
        if (!plan.getUser().getId().equals(user.getId())) {
            throw new SecurityException("Unauthorized access to workout plan");
        }
        workoutPlanRepository.delete(plan);
    }

    private String buildDefaultPrompt(User user, GenerateWorkoutRequestDto req) {
        String level = user.getExperienceLevel() != null ? user.getExperienceLevel().toLowerCase() : "beginner";
        String goal = req.getGoal() != null ? req.getGoal().toLowerCase()
                : (user.getFitnessGoal() != null ? user.getFitnessGoal().toLowerCase().replace('_', ' ') : "strength");
        String targetMuscle = req.getTargetMuscle() != null ? req.getTargetMuscle().toLowerCase() : "chest and back";
        return "I want a 45 minute " + level + " workout for " + targetMuscle + " focused on " + goal;
    }

    private WorkoutPlanDto toDto(WorkoutPlan plan) {
        WorkoutPlanDto dto = new WorkoutPlanDto();
        dto.setId(plan.getId());
        dto.setTitle(plan.getTitle());
        dto.setDescription(plan.getDescription());
        dto.setGoal(plan.getGoal());
        dto.setDifficultyLevel(plan.getDifficultyLevel());
        dto.setDurationMinutes(plan.getDurationMinutes());
        dto.setFrequencyPerWeek(plan.getFrequencyPerWeek());
        dto.setSource(plan.getSource());
        dto.setCreatedAt(plan.getCreatedAt());
        dto.setExercises(plan.getExercises().stream().map(e -> {
            WorkoutPlanExerciseDto eDto = new WorkoutPlanExerciseDto();
            eDto.setId(e.getId());
            eDto.setExerciseId(e.getExercise() != null ? e.getExercise().getId() : null);
            eDto.setExternalExerciseId(e.getExternalExerciseId());
            eDto.setExerciseName(e.getExerciseName());
            eDto.setImageUrl(e.getExercise() != null ? e.getExercise().getImageUrl() : null);
            eDto.setOrderIndex(e.getOrderIndex());
            eDto.setTargetSets(e.getTargetSets());
            eDto.setTargetReps(e.getTargetReps());
            eDto.setRestSeconds(e.getRestSeconds());
            eDto.setNotes(e.getNotes());
            return eDto;
        }).toList());
        return dto;
    }

    public static class GenerateWorkoutRequestDto {
        private String title;
        private String prompt;
        private String goal;
        private String targetMuscle;
        private Integer frequencyPerWeek = 3;
        @Min(1) @Max(15)
        private Integer exerciseCount = 5;

        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getPrompt() { return prompt; }
        public void setPrompt(String prompt) { this.prompt = prompt; }
        public String getGoal() { return goal; }
        public void setGoal(String goal) { this.goal = goal; }
        public String getTargetMuscle() { return targetMuscle; }
        public void setTargetMuscle(String targetMuscle) { this.targetMuscle = targetMuscle; }
        public Integer getFrequencyPerWeek() { return frequencyPerWeek; }
        public void setFrequencyPerWeek(Integer frequencyPerWeek) { this.frequencyPerWeek = frequencyPerWeek; }
        public Integer getExerciseCount() { return exerciseCount; }
        public void setExerciseCount(Integer exerciseCount) { this.exerciseCount = exerciseCount; }
    }

    public static class WorkoutPlanDto {
        private Long id;
        @NotBlank(message = "Title is required")
        private String title;
        private String description;
        private String goal;
        private String difficultyLevel;
        private Integer durationMinutes;
        private Integer frequencyPerWeek;
        private String source;
        private List<WorkoutPlanExerciseDto> exercises;
        private LocalDateTime createdAt;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public String getGoal() { return goal; }
        public void setGoal(String goal) { this.goal = goal; }
        public String getDifficultyLevel() { return difficultyLevel; }
        public void setDifficultyLevel(String difficultyLevel) { this.difficultyLevel = difficultyLevel; }
        public Integer getDurationMinutes() { return durationMinutes; }
        public void setDurationMinutes(Integer durationMinutes) { this.durationMinutes = durationMinutes; }
        public Integer getFrequencyPerWeek() { return frequencyPerWeek; }
        public void setFrequencyPerWeek(Integer frequencyPerWeek) { this.frequencyPerWeek = frequencyPerWeek; }
        public String getSource() { return source; }
        public void setSource(String source) { this.source = source; }
        public List<WorkoutPlanExerciseDto> getExercises() { return exercises; }
        public void setExercises(List<WorkoutPlanExerciseDto> exercises) { this.exercises = exercises; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    }

    public static class WorkoutPlanExerciseDto {
        private Long id;
        private Long exerciseId;
        private String externalExerciseId;
        @NotBlank(message = "Exercise name is required")
        private String exerciseName;
        private String imageUrl;
        private Integer orderIndex;
        private Integer targetSets;
        private String targetReps;
        private Integer restSeconds;
        private String notes;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Long getExerciseId() { return exerciseId; }
        public void setExerciseId(Long exerciseId) { this.exerciseId = exerciseId; }
        public String getExternalExerciseId() { return externalExerciseId; }
        public void setExternalExerciseId(String externalExerciseId) { this.externalExerciseId = externalExerciseId; }
        public String getExerciseName() { return exerciseName; }
        public void setExerciseName(String exerciseName) { this.exerciseName = exerciseName; }
        public String getImageUrl() { return imageUrl; }
        public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
        public Integer getOrderIndex() { return orderIndex; }
        public void setOrderIndex(Integer orderIndex) { this.orderIndex = orderIndex; }
        public Integer getTargetSets() { return targetSets; }
        public void setTargetSets(Integer targetSets) { this.targetSets = targetSets; }
        public String getTargetReps() { return targetReps; }
        public void setTargetReps(String targetReps) { this.targetReps = targetReps; }
        public Integer getRestSeconds() { return restSeconds; }
        public void setRestSeconds(Integer restSeconds) { this.restSeconds = restSeconds; }
        public String getNotes() { return notes; }
        public void setNotes(String notes) { this.notes = notes; }
    }
}
