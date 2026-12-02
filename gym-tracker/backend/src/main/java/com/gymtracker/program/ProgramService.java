package com.gymtracker.program;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gymtracker.ai.AiDtos;
import com.gymtracker.ai.AiServiceClient;
import com.gymtracker.model.Equipment;
import com.gymtracker.model.Exercise;
import com.gymtracker.model.MuscleGroup;
import com.gymtracker.model.User;
import com.gymtracker.model.WorkoutSession;
import com.gymtracker.profile.ProfileService;
import com.gymtracker.repository.WorkoutSessionRepository;
import com.gymtracker.service.ExerciseService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class ProgramService {

    private final WorkoutProgramRepository programRepository;
    private final ProgramVersionRepository versionRepository;
    private final ProgramFeedbackRepository feedbackRepository;
    private final ProgramAdaptationHistoryRepository adaptationRepository;
    private final WorkoutSessionRepository workoutSessionRepository;
    private final ExerciseService exerciseService;
    private final AiServiceClient aiServiceClient;
    private final ProfileService profileService;
    private final ObjectMapper objectMapper;

    public ProgramService(WorkoutProgramRepository programRepository,
                          ProgramVersionRepository versionRepository,
                          ProgramFeedbackRepository feedbackRepository,
                          ProgramAdaptationHistoryRepository adaptationRepository,
                          WorkoutSessionRepository workoutSessionRepository,
                          ExerciseService exerciseService,
                          AiServiceClient aiServiceClient,
                          ProfileService profileService,
                          ObjectMapper objectMapper) {
        this.programRepository = programRepository;
        this.versionRepository = versionRepository;
        this.feedbackRepository = feedbackRepository;
        this.adaptationRepository = adaptationRepository;
        this.workoutSessionRepository = workoutSessionRepository;
        this.exerciseService = exerciseService;
        this.aiServiceClient = aiServiceClient;
        this.profileService = profileService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public ProgramDtos.ProgramDto generateProgram(User user,
                                                  AiDtos.ProgramRequestDto request,
                                                  String idempotencyKey) {
        if (idempotencyKey != null && !idempotencyKey.isBlank()) {
            var existing = programRepository.findFirstByUserIdAndIdempotencyKey(user.getId(), idempotencyKey);
            if (existing.isPresent()) {
                return toProgramDto(existing.get(), true);
            }
        }

        AiDtos.ProgramTemplateDto template = aiServiceClient.generateProgram(buildAiRequest(user, request));
        if (template == null || template.getSessions() == null || template.getSessions().isEmpty()) {
            throw new IllegalArgumentException("Program generator returned an empty program");
        }

        WorkoutProgram program = new WorkoutProgram();
        program.setUser(user);
        program.setTitle(defaultTitle(template, request));
        program.setGoal(template.getGoal() != null ? template.getGoal() : request.getGoal());
        program.setExperienceLevel(template.getExperienceLevel());
        program.setSplit(template.getSplit());
        program.setDaysPerWeek(template.getDaysPerWeek() != null ? template.getDaysPerWeek() : request.getDaysPerWeek());
        program.setWeeks(template.getWeeks() != null ? template.getWeeks() : request.getWeeks());
        program.setStatus("ACTIVE");
        program.setSource("AI_GENERATED");
        program.setCurrentVersionNumber(1);
        program.setGeneratorVersion(template.getGeneratorVersion());
        program.setSeed(template.getSeed());
        program.setIdempotencyKey(idempotencyKey);
        program.setGenerationConstraintsJson(writeJson(buildConstraints(request)));
        program.setStartDate(LocalDate.now());

        ProgramVersion version = new ProgramVersion();
        version.setVersionNumber(1);
        version.setOrigin("AI_GENERATED");
        version.setGeneratorVersion(template.getGeneratorVersion());
        version.setSeed(template.getSeed());
        version.setWeeklyVolumeJson(writeJson(template.getWeeklyVolumeSets()));
        version.setAssumptionsJson(writeJson(template.getAssumptions()));
        version.setNotes("Initial AI-generated mesocycle");
        applyProgression(version, template.getProgression());

        for (AiDtos.ProgramDayDto dayDto : template.getSessions()) {
            version.addDay(buildDay(dayDto));
        }

        program.addVersion(version);
        return toProgramDto(programRepository.save(program), true);
    }

    @Transactional(readOnly = true)
    public List<ProgramDtos.ProgramSummaryDto> listPrograms(User user) {
        return programRepository.findByUserIdOrderByCreatedAtDesc(user.getId())
                .stream()
                .map(this::toSummaryDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProgramDtos.ProgramDto getProgram(User user, Long programId) {
        return toProgramDto(requireOwnedProgram(user, programId), true);
    }

    @Transactional(readOnly = true)
    public ProgramDtos.ProgramVersionDto getVersion(User user, Long programId, Integer versionNumber) {
        WorkoutProgram program = requireOwnedProgram(user, programId);
        ProgramVersion version = versionRepository.findByProgramIdAndVersionNumber(program.getId(), versionNumber)
                .orElseThrow(() -> new IllegalArgumentException("Program version not found: " + versionNumber));
        return toVersionDto(version, true);
    }

    @Transactional
    public ProgramDtos.ProgramDto updateStatus(User user, Long programId, String status) {
        WorkoutProgram program = requireOwnedProgram(user, programId);
        String normalized = status == null ? "" : status.trim().toUpperCase();
        if (!List.of("ACTIVE", "PAUSED", "COMPLETED", "ARCHIVED").contains(normalized)) {
            throw new IllegalArgumentException("Invalid program status: " + status);
        }
        program.setStatus(normalized);
        return toProgramDto(programRepository.save(program), true);
    }

    @Transactional
    public void deleteProgram(User user, Long programId) {
        WorkoutProgram program = requireOwnedProgram(user, programId);
        programRepository.delete(program);
    }

    @Transactional
    public ProgramDtos.ProgramFeedbackDto submitFeedback(User user,
                                                          Long programId,
                                                          ProgramDtos.ProgramFeedbackRequest request) {
        WorkoutProgram program = requireOwnedProgram(user, programId);
        ProgramVersion current = versionRepository.findByProgramIdAndVersionNumber(
                program.getId(), program.getCurrentVersionNumber()).orElse(null);

        ProgramFeedback feedback = new ProgramFeedback();
        feedback.setUser(user);
        feedback.setProgram(program);
        feedback.setProgramVersion(current);
        if (request.getWorkoutSessionId() != null) {
            WorkoutSession session = workoutSessionRepository.findById(request.getWorkoutSessionId())
                    .orElseThrow(() -> new IllegalArgumentException("Workout session not found"));
            if (!session.getUser().getId().equals(user.getId())) {
                throw new SecurityException("Unauthorized access to workout session");
            }
            feedback.setWorkoutSession(session);
        }
        feedback.setWeekIndex(request.getWeekIndex());
        feedback.setDayIndex(request.getDayIndex());
        feedback.setDifficulty(request.getDifficulty());
        feedback.setPainLevel(request.getPainLevel());
        feedback.setCompletionPct(request.getCompletionPct());
        feedback.setNotes(request.getNotes());
        return toFeedbackDto(feedbackRepository.save(feedback));
    }

    @Transactional(readOnly = true)
    public List<ProgramDtos.ProgramFeedbackDto> getFeedback(User user, Long programId) {
        requireOwnedProgram(user, programId);
        return feedbackRepository.findByProgramIdOrderByCreatedAtDesc(programId)
                .stream()
                .map(this::toFeedbackDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProgramDtos.ProgramEvaluationDto evaluateProgram(User user, Long programId) {
        WorkoutProgram program = requireOwnedProgram(user, programId);
        return evaluateInternal(program);
    }

    @Transactional
    public ProgramDtos.ProgramDto reassessProgram(User user, Long programId) {
        WorkoutProgram program = requireOwnedProgramForUpdate(user, programId);
        ProgramVersion current = versionRepository
                .findByProgramIdAndVersionNumber(program.getId(), program.getCurrentVersionNumber())
                .orElseThrow(() -> new IllegalArgumentException("No current program version to reassess"));

        ProgramDtos.ProgramEvaluationDto evaluation = evaluateInternal(program);
        ProgramEvaluator.AdaptationResult adaptation = ProgramEvaluator.adapt(program, current, evaluation);
        ProgramVersion next = adaptation.version();
        next.setWeeklyVolumeJson(writeJson(adaptation.weeklyVolumeSets()));
        next.setNotes(adaptation.reason());
        next.setProgram(program);
        next = versionRepository.save(next);
        program.setCurrentVersionNumber(next.getVersionNumber());
        programRepository.save(program);

        ProgramAdaptationHistory history = new ProgramAdaptationHistory();
        history.setProgram(program);
        history.setFromVersion(current);
        history.setToVersion(next);
        history.setOrigin("AI_ADAPTATION");
        history.setReason(adaptation.reason());
        history.setChangesJson(writeJson(adaptation.changes()));
        adaptationRepository.save(history);

        return toProgramDto(program, true);
    }

    private ProgramDtos.ProgramEvaluationDto evaluateInternal(WorkoutProgram program) {
        ProgramVersion current = versionRepository
                .findByProgramIdAndVersionNumber(program.getId(), program.getCurrentVersionNumber())
                .orElse(null);
        List<WorkoutSession> sessions = current == null
                ? List.of()
                : workoutSessionRepository.findByUserIdAndProgramVersionIdOrderBySessionDateAsc(
                        program.getUser().getId(), current.getId());
        List<ProgramFeedback> feedback = feedbackRepository
                .findByProgramIdOrderByCreatedAtDesc(program.getId())
                .stream()
                .filter(item -> item.getProgramVersion() == null
                        || (current != null && current.getId() != null
                        && current.getId().equals(item.getProgramVersion().getId())))
                .toList();
        return ProgramEvaluator.evaluate(program, current, sessions, feedback, LocalDate.now());
    }

    @Transactional(readOnly = true)
    public List<ProgramDtos.ProgramAdaptationDto> getAdaptationHistory(User user, Long programId) {
        requireOwnedProgram(user, programId);
        return adaptationRepository.findByProgramIdOrderByCreatedAtDesc(programId)
                .stream()
                .map(this::toAdaptationDto)
                .toList();
    }

    WorkoutProgram requireOwnedProgram(User user, Long programId) {
        WorkoutProgram program = programRepository.findById(programId)
                .orElseThrow(() -> new IllegalArgumentException("Workout program not found: " + programId));
        if (!program.getUser().getId().equals(user.getId())) {
            throw new SecurityException("Unauthorized access to workout program");
        }
        return program;
    }

    WorkoutProgram requireOwnedProgramForUpdate(User user, Long programId) {
        WorkoutProgram program = programRepository.findByIdForUpdate(programId)
                .orElseThrow(() -> new IllegalArgumentException("Workout program not found: " + programId));
        if (!program.getUser().getId().equals(user.getId())) {
            throw new SecurityException("Unauthorized access to workout program");
        }
        return program;
    }

    private WorkoutDay buildDay(AiDtos.ProgramDayDto dayDto) {
        WorkoutDay day = new WorkoutDay();
        day.setDayIndex(dayDto.getDayIndex());
        day.setName(dayDto.getName());
        day.setFocusMuscles(dayDto.getFocusMuscles() != null ? String.join(", ", dayDto.getFocusMuscles()) : null);
        day.setEstimatedDurationMinutes(dayDto.getEstimatedDurationMinutes());

        int order = 0;
        for (AiDtos.ProgramExerciseDto exerciseDto : safeList(dayDto.getExercises())) {
            ProgramDayExercise exercise = new ProgramDayExercise();
            try {
                Exercise resolved = exerciseService.resolveOrImportExternalExercise(
                        exerciseDto.getExerciseId(),
                        exerciseDto.getName(),
                        exerciseDto.getDescription(),
                        exerciseDto.getImageUrl(),
                        mapMuscleGroup(exerciseDto.getPrimaryMuscles()),
                        mapEquipment(exerciseDto.getEquipment()),
                        exerciseDto.getLevel()
                );
                exercise.setExercise(resolved);
            } catch (RuntimeException ex) {
                exercise.setExercise(null);
            }
            exercise.setExternalExerciseId(exerciseDto.getExerciseId());
            exercise.setExerciseName(exerciseDto.getName() != null ? exerciseDto.getName() : "Generated Exercise");
            exercise.setDescription(exerciseDto.getDescription());
            exercise.setImageUrl(exerciseDto.getImageUrl());
            exercise.setPrimaryMuscles(String.join(", ", safeList(exerciseDto.getPrimaryMuscles())));
            exercise.setSecondaryMuscles(String.join(", ", safeList(exerciseDto.getSecondaryMuscles())));
            exercise.setEquipment(exerciseDto.getEquipment());
            exercise.setLevel(exerciseDto.getLevel());
            exercise.setIsCompound(Boolean.TRUE.equals(exerciseDto.getIsCompound()));
            exercise.setOrderIndex(exerciseDto.getOrderIndex() != null ? exerciseDto.getOrderIndex() : order);
            exercise.setSets(exerciseDto.getSets() != null ? exerciseDto.getSets() : 3);
            exercise.setRepsMin(exerciseDto.getRepsMin() != null ? exerciseDto.getRepsMin() : 8);
            exercise.setRepsMax(exerciseDto.getRepsMax() != null ? exerciseDto.getRepsMax() : 12);
            exercise.setRir(exerciseDto.getRir());
            exercise.setRestSeconds(exerciseDto.getRestSeconds() != null ? exerciseDto.getRestSeconds() : 90);
            exercise.setTempo(exerciseDto.getTempo());
            exercise.setProgressionNote(exerciseDto.getProgressionNote());
            exercise.setMatched(exerciseDto.getMatched());
            day.addExercise(exercise);
            order++;
        }
        return day;
    }

    private void applyProgression(ProgramVersion version, AiDtos.ProgressionRuleDto rule) {
        if (rule == null) {
            version.setProgressionType("double_progression");
            return;
        }
        version.setProgressionType(rule.getType());
        version.setDeloadWeek(rule.getDeloadWeek());
        version.setWeeklyLoadIncrementPct(rule.getWeeklyLoadIncrementPct());
        version.setWeeklySetIncrement(rule.getWeeklySetIncrement());
        version.setReassessment(rule.getReassessment());
    }

    private Map<String, Object> buildAiRequest(User user, AiDtos.ProgramRequestDto request) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("request", request.getRequest().trim());
        Map<String, Object> profile = profileService.buildMlProfileMap(user);
        if (profile != null && !profile.isEmpty()) {
            body.put("profile", profile);
        }
        if (request.getGoal() != null && !request.getGoal().isBlank()) {
            body.put("goal", request.getGoal());
        }
        if (request.getExperienceLevel() != null && !request.getExperienceLevel().isBlank()) {
            body.put("experience_level", request.getExperienceLevel());
        }
        body.put("days_per_week", request.getDaysPerWeek());
        body.put("session_duration_minutes", request.getSessionDurationMinutes());
        body.put("weeks", request.getWeeks());
        if (request.getExercisesPerDay() != null) {
            body.put("exercises_per_day", request.getExercisesPerDay());
        }
        if (request.getSplit() != null && !request.getSplit().isBlank()) {
            body.put("split_preference", request.getSplit());
        }
        body.put("equipment_available", safeList(request.getEquipmentAvailable()));
        body.put("excluded_equipment", safeList(request.getExcludedEquipment()));
        body.put("excluded_muscles", safeList(request.getExcludedMuscles()));
        if (request.getSeed() != null) {
            body.put("seed", request.getSeed());
        }
        return body;
    }

    private String defaultTitle(AiDtos.ProgramTemplateDto template, AiDtos.ProgramRequestDto request) {
        if (template.getTitle() != null && !template.getTitle().isBlank()) {
            return template.getTitle();
        }
        if (request.getGoal() != null && !request.getGoal().isBlank()) {
            return request.getGoal().replace('_', ' ') + " Program";
        }
        return "AI Training Program";
    }

    private ProgramDtos.ProgramSummaryDto toSummaryDto(WorkoutProgram program) {
        ProgramDtos.ProgramSummaryDto dto = new ProgramDtos.ProgramSummaryDto();
        dto.setId(program.getId());
        dto.setTitle(program.getTitle());
        dto.setGoal(program.getGoal());
        dto.setSplit(program.getSplit());
        dto.setDaysPerWeek(program.getDaysPerWeek());
        dto.setWeeks(program.getWeeks());
        dto.setStatus(program.getStatus());
        dto.setCurrentVersionNumber(program.getCurrentVersionNumber());
        dto.setStartDate(program.getStartDate());
        dto.setCreatedAt(program.getCreatedAt());

        versionRepository.findByProgramIdOrderByVersionNumberDesc(program.getId()).stream().findFirst().ifPresent(version -> {
            dto.setWeeklyVolumeSets(readMap(version.getWeeklyVolumeJson()));
            int total = version.getDays().stream().mapToInt(day -> day.getExercises().size()).sum();
            dto.setTotalExercises(total);
        });
        return dto;
    }

    ProgramDtos.ProgramDto toProgramDto(WorkoutProgram program, boolean includeVersions) {
        ProgramDtos.ProgramDto dto = new ProgramDtos.ProgramDto();
        dto.setId(program.getId());
        dto.setTitle(program.getTitle());
        dto.setGoal(program.getGoal());
        dto.setExperienceLevel(program.getExperienceLevel());
        dto.setSplit(program.getSplit());
        dto.setDaysPerWeek(program.getDaysPerWeek());
        dto.setWeeks(program.getWeeks());
        dto.setStatus(program.getStatus());
        dto.setSource(program.getSource());
        dto.setCurrentVersionNumber(program.getCurrentVersionNumber());
        dto.setGeneratorVersion(program.getGeneratorVersion());
        dto.setSeed(program.getSeed());
        dto.setStartDate(program.getStartDate());
        dto.setCreatedAt(program.getCreatedAt());
        dto.setUpdatedAt(program.getUpdatedAt());
        dto.setConstraints(readConstraints(program.getGenerationConstraintsJson()));

        List<ProgramVersion> versions = versionRepository.findByProgramIdOrderByVersionNumberDesc(program.getId());
        ProgramVersion current = versions.stream()
                .filter(version -> version.getVersionNumber().equals(program.getCurrentVersionNumber()))
                .findFirst()
                .orElse(versions.isEmpty() ? null : versions.get(0));
        if (current != null) {
            dto.setVersion(toVersionDto(current, true));
        }
        if (includeVersions) {
            dto.setVersions(versions.stream().map(version -> toVersionDto(version, false)).toList());
        }
        return dto;
    }

    private ProgramDtos.ProgramVersionDto toVersionDto(ProgramVersion version, boolean includeDays) {
        ProgramDtos.ProgramVersionDto dto = new ProgramDtos.ProgramVersionDto();
        dto.setId(version.getId());
        dto.setVersionNumber(version.getVersionNumber());
        dto.setOrigin(version.getOrigin());
        dto.setGeneratorVersion(version.getGeneratorVersion());
        dto.setSeed(version.getSeed());
        dto.setProgressionType(version.getProgressionType());
        dto.setDeloadWeek(version.getDeloadWeek());
        dto.setWeeklyLoadIncrementPct(version.getWeeklyLoadIncrementPct());
        dto.setWeeklySetIncrement(version.getWeeklySetIncrement());
        dto.setReassessment(version.getReassessment());
        dto.setWeeklyVolumeSets(readMap(version.getWeeklyVolumeJson()));
        dto.setAssumptions(readList(version.getAssumptionsJson()));
        dto.setNotes(version.getNotes());
        dto.setCreatedAt(version.getCreatedAt());
        if (includeDays) {
            dto.setDays(version.getDays().stream().map(this::toDayDto).toList());
        }
        return dto;
    }

    private ProgramDtos.ProgramDayDto toDayDto(WorkoutDay day) {
        ProgramDtos.ProgramDayDto dto = new ProgramDtos.ProgramDayDto();
        dto.setId(day.getId());
        dto.setDayIndex(day.getDayIndex());
        dto.setName(day.getName());
        dto.setFocusMuscles(splitCsv(day.getFocusMuscles()));
        dto.setEstimatedDurationMinutes(day.getEstimatedDurationMinutes());
        dto.setExercises(day.getExercises().stream().map(this::toExerciseDto).toList());
        return dto;
    }

    private ProgramDtos.ProgramExerciseDto toExerciseDto(ProgramDayExercise exercise) {
        ProgramDtos.ProgramExerciseDto dto = new ProgramDtos.ProgramExerciseDto();
        dto.setId(exercise.getId());
        dto.setExerciseId(exercise.getExercise() != null ? exercise.getExercise().getId() : null);
        dto.setExternalExerciseId(exercise.getExternalExerciseId());
        dto.setExerciseName(exercise.getExerciseName());
        dto.setDescription(exercise.getDescription());
        dto.setImageUrl(exercise.getImageUrl());
        dto.setPrimaryMuscles(splitCsv(exercise.getPrimaryMuscles()));
        dto.setSecondaryMuscles(splitCsv(exercise.getSecondaryMuscles()));
        dto.setEquipment(exercise.getEquipment());
        dto.setLevel(exercise.getLevel());
        dto.setIsCompound(exercise.getIsCompound());
        dto.setOrderIndex(exercise.getOrderIndex());
        dto.setSets(exercise.getSets());
        dto.setRepsMin(exercise.getRepsMin());
        dto.setRepsMax(exercise.getRepsMax());
        dto.setRir(exercise.getRir());
        dto.setRestSeconds(exercise.getRestSeconds());
        dto.setTempo(exercise.getTempo());
        dto.setProgressionNote(exercise.getProgressionNote());
        dto.setMatched(exercise.getMatched());
        return dto;
    }

    private ProgramDtos.ProgramFeedbackDto toFeedbackDto(ProgramFeedback feedback) {
        ProgramDtos.ProgramFeedbackDto dto = new ProgramDtos.ProgramFeedbackDto();
        dto.setId(feedback.getId());
        dto.setProgramId(feedback.getProgram().getId());
        dto.setWeekIndex(feedback.getWeekIndex());
        dto.setDayIndex(feedback.getDayIndex());
        dto.setDifficulty(feedback.getDifficulty());
        dto.setPainLevel(feedback.getPainLevel());
        dto.setCompletionPct(feedback.getCompletionPct());
        dto.setNotes(feedback.getNotes());
        dto.setCreatedAt(feedback.getCreatedAt());
        return dto;
    }

    private ProgramDtos.ProgramAdaptationDto toAdaptationDto(ProgramAdaptationHistory history) {
        ProgramDtos.ProgramAdaptationDto dto = new ProgramDtos.ProgramAdaptationDto();
        dto.setId(history.getId());
        dto.setFromVersion(history.getFromVersion() != null ? history.getFromVersion().getVersionNumber() : null);
        dto.setToVersion(history.getToVersion() != null ? history.getToVersion().getVersionNumber() : null);
        dto.setOrigin(history.getOrigin());
        dto.setReason(history.getReason());
        dto.setChangesJson(history.getChangesJson());
        dto.setCreatedAt(history.getCreatedAt());
        return dto;
    }

    private ProgramDtos.ProgramConstraintsDto buildConstraints(AiDtos.ProgramRequestDto request) {
        ProgramDtos.ProgramConstraintsDto constraints = new ProgramDtos.ProgramConstraintsDto();
        constraints.setSessionDurationMinutes(request.getSessionDurationMinutes());
        constraints.setDaysPerWeek(request.getDaysPerWeek());
        constraints.setEquipmentAvailable(new ArrayList<>(safeList(request.getEquipmentAvailable())));
        constraints.setExcludedEquipment(new ArrayList<>(safeList(request.getExcludedEquipment())));
        constraints.setExcludedMuscles(new ArrayList<>(safeList(request.getExcludedMuscles())));
        return constraints;
    }

    private ProgramDtos.ProgramConstraintsDto readConstraints(String json) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readValue(json, ProgramDtos.ProgramConstraintsDto.class);
        } catch (JsonProcessingException ex) {
            return null;
        }
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value != null ? value : Map.of());
        } catch (JsonProcessingException ex) {
            return value instanceof Map ? "{}" : "[]";
        }
    }

    private Map<String, Integer> readMap(String json) {
        if (json == null || json.isBlank()) {
            return Map.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<LinkedHashMap<String, Integer>>() {});
        } catch (JsonProcessingException ex) {
            return Map.of();
        }
    }

    private List<String> readList(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<ArrayList<String>>() {});
        } catch (JsonProcessingException ex) {
            return List.of();
        }
    }

    private List<String> splitCsv(String value) {
        if (value == null || value.isBlank()) {
            return List.of();
        }
        List<String> items = new ArrayList<>();
        for (String part : value.split(",")) {
            if (!part.isBlank()) {
                items.add(part.trim());
            }
        }
        return items;
    }

    private <T> List<T> safeList(List<T> values) {
        return values != null ? values : List.of();
    }

    private MuscleGroup mapMuscleGroup(List<String> muscles) {
        if (muscles == null || muscles.isEmpty()) {
            return MuscleGroup.FULL_BODY;
        }
        String key = ProgramMetrics.volumeKey(String.join(", ", muscles));
        return switch (key) {
            case "chest" -> MuscleGroup.CHEST;
            case "back" -> MuscleGroup.BACK;
            case "shoulders" -> MuscleGroup.SHOULDERS;
            case "biceps" -> MuscleGroup.BICEPS;
            case "triceps" -> MuscleGroup.TRICEPS;
            case "core" -> MuscleGroup.CORE;
            case "calves" -> MuscleGroup.CALVES;
            case "quads", "hamstrings", "glutes", "legs" -> MuscleGroup.LEGS;
            default -> MuscleGroup.FULL_BODY;
        };
    }

    private Equipment mapEquipment(String raw) {
        if (raw == null || raw.isBlank()) {
            return Equipment.OTHER;
        }
        String normalized = raw.trim().toLowerCase().replace('_', ' ');
        if (normalized.contains("barbell") || normalized.contains("ez")) return Equipment.BARBELL;
        if (normalized.contains("dumbbell")) return Equipment.DUMBBELL;
        if (normalized.contains("cable")) return Equipment.CABLE;
        if (normalized.contains("smith")) return Equipment.SMITH_MACHINE;
        if (normalized.contains("machine")) return Equipment.MACHINE;
        if (normalized.contains("kettlebell")) return Equipment.KETTLEBELL;
        if (normalized.contains("body")) return Equipment.BODYWEIGHT;
        return Equipment.OTHER;
    }
}
