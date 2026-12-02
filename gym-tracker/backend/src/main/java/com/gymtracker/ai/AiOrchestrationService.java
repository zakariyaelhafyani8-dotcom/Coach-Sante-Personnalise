package com.gymtracker.ai;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gymtracker.history.HistoryService;
import com.gymtracker.lifestyle.DailyActivity;
import com.gymtracker.lifestyle.DailyActivityRepository;
import com.gymtracker.lifestyle.LifestyleRecord;
import com.gymtracker.lifestyle.LifestyleRecordRepository;
import com.gymtracker.lifestyle.SleepRecord;
import com.gymtracker.lifestyle.SleepRecordRepository;
import com.gymtracker.model.User;
import com.gymtracker.notification.NotificationService;
import com.gymtracker.profile.HealthProfile;
import com.gymtracker.profile.ProfileService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class AiOrchestrationService {

    private final AiServiceClient aiServiceClient;
    private final ProfileService profileService;
    private final HistoryService historyService;
    private final NotificationService notificationService;
    private final ChatMessageRepository chatMessageRepository;
    private final LifestyleRecordRepository lifestyleRecordRepository;
    private final SleepRecordRepository sleepRecordRepository;
    private final DailyActivityRepository dailyActivityRepository;
    private final ObjectMapper objectMapper;

    public AiOrchestrationService(AiServiceClient aiServiceClient,
                                  ProfileService profileService,
                                  HistoryService historyService,
                                  NotificationService notificationService,
                                  ChatMessageRepository chatMessageRepository,
                                  LifestyleRecordRepository lifestyleRecordRepository,
                                  SleepRecordRepository sleepRecordRepository,
                                  DailyActivityRepository dailyActivityRepository,
                                  ObjectMapper objectMapper) {
        this.aiServiceClient = aiServiceClient;
        this.profileService = profileService;
        this.historyService = historyService;
        this.notificationService = notificationService;
        this.chatMessageRepository = chatMessageRepository;
        this.lifestyleRecordRepository = lifestyleRecordRepository;
        this.sleepRecordRepository = sleepRecordRepository;
        this.dailyActivityRepository = dailyActivityRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public AiDtos.CoachResponseDto coach(User user, AiDtos.CoachRequest request) {
        String text = request.getMessage().trim();
        ChatMessage userMsg = new ChatMessage();
        userMsg.setUser(user);
        userMsg.setSender("USER");
        userMsg.setMessage(text);
        chatMessageRepository.save(userMsg);

        AiDtos.ParsedRequestDto parsed = aiServiceClient.parseNlp(text);
        Map<String, Object> profileMap = profileService.buildMlProfileMap(user);

        List<AiDtos.ExerciseRecItemDto> recommendations = List.of();
        String canonical = parsed.getRecommenderRequest();
        if (canonical != null && !canonical.isBlank()) {
            int topN = request.getTopN() != null ? request.getTopN() : 5;
            double lambda = request.getLambda() != null ? request.getLambda() : 0.7;
            AiDtos.ExerciseRecResponseDto recResp = aiServiceClient.recommendExercises(
                    canonical,
                    profileMap,
                    parsed.getExcludedEquipment(),
                    parsed.getExcludedMuscles(),
                    topN,
                    lambda
            );
            recommendations = recResp.getRecommendations();
        }

        String reply = buildCoachReply(parsed, recommendations);
        String parsedJson = toJson(parsed);
        String recsJson = toJson(recommendations);

        ChatMessage coachMsg = new ChatMessage();
        coachMsg.setUser(user);
        coachMsg.setSender("COACH");
        coachMsg.setMessage(reply);
        coachMsg.setParsedIntent(parsed.getIntent());
        coachMsg.setParsedJson(parsedJson);
        coachMsg.setRecommendationsJson(recsJson);
        chatMessageRepository.save(coachMsg);

        historyService.saveRecommendation(
                user,
                "NLP_EXERCISE",
                toJson(Map.of("message", text, "canonical", canonical != null ? canonical : "")),
                recsJson,
                "Intent: " + parsed.getIntent() + " (" + recommendations.size() + " exercises)"
        );

        return new AiDtos.CoachResponseDto(reply, parsed, recommendations, LocalDateTime.now());
    }

    @Transactional(readOnly = true)
    public List<AiDtos.ChatMessageDto> getChatHistory(User user) {
        return chatMessageRepository.findByUserIdOrderByCreatedAtAsc(user.getId()).stream()
                .map(m -> new AiDtos.ChatMessageDto(
                        m.getId(), m.getSender(), m.getMessage(), m.getParsedIntent(),
                        m.getParsedJson(), m.getRecommendationsJson(), m.getCreatedAt()
                ))
                .toList();
    }

    @Transactional
    public AiDtos.ExerciseRecResponseDto recommendExercises(User user, AiDtos.ExerciseRecommendRequest request) {
        Map<String, Object> profileMap = profileService.buildMlProfileMap(user);
        int topN = request.getTopN() != null ? request.getTopN() : 5;
        double lambda = request.getLambda() != null ? request.getLambda() : 0.7;

        AiDtos.ExerciseRecResponseDto response = aiServiceClient.recommendExercises(
                request.getRequest().trim(),
                profileMap,
                request.getExcludedEquipment(),
                request.getExcludedMuscles(),
                topN,
                lambda
        );

        historyService.saveRecommendation(
                user,
                "EXERCISE",
                toJson(request),
                toJson(response),
                "Query: " + request.getRequest() + " (" + response.getCount() + " results)"
        );
        return response;
    }

    @Transactional
    public AiDtos.NutritionRecResponseDto recommendNutrition(User user, AiDtos.NutritionRecommendRequest request) {
        Map<String, Object> profileMap = profileService.buildMlProfileMap(user);
        HealthProfile hp = profileService.getOrCreateProfile(user);

        String resolvedGoal = normalizeNutritionGoal(request.getGoal(), hp.getFitnessGoal());
        String resolvedDiet = request.getDiet() != null && !request.getDiet().isBlank()
                ? request.getDiet().trim().toLowerCase()
                : normalizeDiet(hp.getDietaryPreference());

        int topN = request.getTopN() != null ? request.getTopN() : 5;
        AiDtos.NutritionRecResponseDto response = aiServiceClient.recommendNutrition(
                profileMap,
                resolvedGoal,
                resolvedDiet,
                topN,
                request.getExcludedCategories()
        );

        historyService.saveRecommendation(
                user,
                "NUTRITION",
                toJson(Map.of("goal", String.valueOf(response.getGoal()), "diet", String.valueOf(resolvedDiet), "topN", topN)),
                toJson(response),
                "Nutrition goal: " + response.getGoal() + " (" + response.getCount() + " foods)"
        );
        return response;
    }

    @Transactional
    public AiDtos.NutritionPlanRecResponseDto generateNutritionPlan(User user,
                                                                     AiDtos.NutritionPlanGenerateRequest request) {
        Map<String, Object> profileMap = profileService.buildMlProfileMap(user);
        HealthProfile hp = profileService.getOrCreateProfile(user);

        String resolvedGoal = normalizeNutritionGoal(request.getGoal(), hp.getFitnessGoal());
        String resolvedDiet = request.getDiet() != null && !request.getDiet().isBlank()
                ? request.getDiet().trim().toLowerCase()
                : normalizeDiet(hp.getDietaryPreference());
        String planType = request.getPlanType() != null && !request.getPlanType().isBlank()
                ? request.getPlanType().trim().toLowerCase()
                : "daily";
        int mealsPerDay = request.getMealsPerDay() != null ? request.getMealsPerDay() : 4;

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("profile", profileMap);
        body.put("plan_type", planType);
        if (request.getDays() != null) {
            body.put("days", request.getDays());
        }
        if (resolvedGoal != null) {
            body.put("goal", resolvedGoal);
        }
        if (resolvedDiet != null) {
            body.put("diet", resolvedDiet);
        }
        body.put("meals_per_day", mealsPerDay);
        if (request.getDailyCalories() != null) {
            body.put("daily_calories", request.getDailyCalories());
        }
        body.put("excluded_categories", request.getExcludedCategories() != null
                ? request.getExcludedCategories() : List.of());
        if (request.getSeed() != null) {
            body.put("seed", request.getSeed());
        }

        AiDtos.NutritionPlanRecResponseDto response = aiServiceClient.generateNutritionPlan(body);

        historyService.saveRecommendation(
                user,
                "NUTRITION_PLAN",
                toJson(body),
                toJson(response),
                "Nutrition plan: " + planType + ", goal " + String.valueOf(response.getGoal())
                        + " (" + response.getDaysCount() + " day(s))"
        );
        return response;
    }

    @Transactional
    public AiDtos.LifestyleAnalyzeResponseDto analyzeLifestyle(User user, AiDtos.LifestyleAnalyzeRequest request) {
        HealthProfile hp = profileService.getOrCreateProfile(user);
        Map<String, Object> payload = new LinkedHashMap<>();

        Integer age = request.getAge() != null ? request.getAge() : hp.getAge();
        Integer heartRate = request.getHeartRate() != null ? request.getHeartRate() : hp.getRestingHeartRate();
        Integer activityLevel = request.getPhysicalActivityLevel() != null
                ? request.getPhysicalActivityLevel()
                : hp.getPhysicalActivityScore();

        if (age != null) payload.put("age", age);
        if (request.getSleepDuration() != null) payload.put("sleep_duration", request.getSleepDuration());
        if (request.getQualityOfSleep() != null) payload.put("quality_of_sleep", request.getQualityOfSleep());
        if (activityLevel != null) payload.put("physical_activity_level", activityLevel);
        if (request.getStressLevel() != null) payload.put("stress_level", request.getStressLevel());
        if (heartRate != null) payload.put("heart_rate", heartRate);
        if (request.getDailySteps() != null) payload.put("daily_steps", request.getDailySteps());

        if (payload.isEmpty()) {
            throw new IllegalArgumentException("Provide at least one lifestyle metric (sleep, stress, activity, steps, heart rate)");
        }

        AiDtos.LifestyleAnalyzeResponseDto response = aiServiceClient.analyzeLifestyle(payload);

        LocalDate today = LocalDate.now();
        LifestyleRecord record = new LifestyleRecord();
        record.setUser(user);
        record.setRecordedDate(today);
        record.setAge(age);
        record.setSleepDuration(request.getSleepDuration());
        record.setQualityOfSleep(request.getQualityOfSleep());
        record.setPhysicalActivityLevel(activityLevel);
        record.setStressLevel(request.getStressLevel());
        record.setHeartRate(heartRate);
        record.setDailySteps(request.getDailySteps());
        record.setClusterId(response.getCluster());
        record.setClusterLabel(response.getLabel());
        record.setFitScore(response.getFit());
        record.setDistance(response.getDistance());
        record.setTraitsJson(toJson(response.getTraits()));
        record.setStrengthsJson(toJson(response.getStrengths()));
        record.setRisksJson(toJson(response.getRisks()));
        record.setAdviceJson(toJson(response.getAdvice()));
        lifestyleRecordRepository.save(record);

        if (request.getSleepDuration() != null && request.getQualityOfSleep() != null) {
            SleepRecord sleep = new SleepRecord();
            sleep.setUser(user);
            sleep.setRecordDate(today);
            sleep.setDurationHours(request.getSleepDuration());
            sleep.setQualityScore(request.getQualityOfSleep());
            sleep.setSleepDisorder(hp.getSleepDisorder());
            sleepRecordRepository.save(sleep);
        }

        if (request.getDailySteps() != null || request.getStressLevel() != null || heartRate != null) {
            DailyActivity activity = new DailyActivity();
            activity.setUser(user);
            activity.setActivityDate(today);
            activity.setSteps(request.getDailySteps());
            activity.setRestingHeartRate(heartRate);
            activity.setStressLevel(request.getStressLevel());
            dailyActivityRepository.save(activity);
        }

        if (response.getRisks() != null && !response.getRisks().isEmpty()) {
            notificationService.create(
                    user,
                    "Analyse Lifestyle : points d'attention détectés",
                    String.join(" ; ", response.getAdvice()),
                    "LIFESTYLE"
            );
        }

        historyService.saveRecommendation(
                user,
                "LIFESTYLE",
                toJson(payload),
                toJson(response),
                "Cluster " + response.getCluster() + " (" + response.getLabel() + ")"
        );
        return response;
    }

    public Map<String, Object> checkHealth() {
        return aiServiceClient.checkHealth();
    }

    private String buildCoachReply(AiDtos.ParsedRequestDto parsed, List<AiDtos.ExerciseRecItemDto> recommendations) {
        if (recommendations.isEmpty()) {
            if (parsed.getMissingInformation() != null && !parsed.getMissingInformation().isEmpty()) {
                return "Could you clarify: " + String.join(", ", parsed.getMissingInformation()) + "?";
            }
            return "No matching exercises found for your constraints. Try broadening your equipment or muscle selection.";
        }
        StringBuilder sb = new StringBuilder();
        sb.append("Intent detected: ").append(parsed.getIntent()).append(". ");
        sb.append("Recommended ").append(recommendations.size()).append(" exercises");
        if (parsed.getDurationMinutes() != null) {
            sb.append(" for ~").append(parsed.getDurationMinutes()).append(" minutes");
        }
        if (parsed.getExcludedEquipment() != null && !parsed.getExcludedEquipment().isEmpty()) {
            sb.append(" (excluding ").append(String.join(", ", parsed.getExcludedEquipment())).append(")");
        }
        sb.append(".");
        if (parsed.getMissingInformation() != null && !parsed.getMissingInformation().isEmpty()) {
            sb.append(" You can also specify: ").append(String.join(", ", parsed.getMissingInformation())).append(".");
        }
        return sb.toString();
    }

    private String normalizeNutritionGoal(String explicitGoal, String fitnessGoal) {
        if (explicitGoal != null && !explicitGoal.isBlank()) {
            return explicitGoal.trim().toLowerCase();
        }
        if (fitnessGoal == null) {
            return null; // Let Python infer from profile BMI & activity
        }
        return switch (fitnessGoal.trim().toUpperCase()) {
            case "FAT_LOSS", "WEIGHT_LOSS" -> "weight_loss";
            case "MUSCLE_GAIN", "HYPERTROPHY" -> "muscle_gain";
            case "GENERAL_FITNESS", "MAINTENANCE" -> "maintenance";
            default -> null;
        };
    }

    private String normalizeDiet(String dietaryPreference) {
        if (dietaryPreference == null || dietaryPreference.isBlank()) {
            return null;
        }
        String clean = dietaryPreference.trim().toLowerCase();
        return switch (clean) {
            case "none", "vegetarian", "vegan", "halal", "gluten_free" -> clean;
            default -> null;
        };
    }

    private String toJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            return "{}";
        }
    }
}
