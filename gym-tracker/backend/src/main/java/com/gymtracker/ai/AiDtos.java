package com.gymtracker.ai;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public final class AiDtos {
    private AiDtos() {}

    // --- Frontend -> Spring Boot Request DTOs ---

    public static class CoachRequest {
        @NotBlank(message = "Message is required")
        private String message;
        @Min(1) @Max(20)
        private Integer topN = 5;
        private Double lambda = 0.7;

        public String getMessage() { return message; }
        public void setMessage(String message) { this.message = message; }
        public Integer getTopN() { return topN; }
        public void setTopN(Integer topN) { this.topN = topN; }
        public Double getLambda() { return lambda; }
        public void setLambda(Double lambda) { this.lambda = lambda; }
    }

    public static class ExerciseRecommendRequest {
        @NotBlank(message = "Request query is required")
        private String request;
        @Min(1) @Max(20)
        private Integer topN = 5;
        private Double lambda = 0.7;
        private List<String> excludedEquipment = List.of();
        private List<String> excludedMuscles = List.of();

        public String getRequest() { return request; }
        public void setRequest(String request) { this.request = request; }
        public Integer getTopN() { return topN; }
        public void setTopN(Integer topN) { this.topN = topN; }
        public Double getLambda() { return lambda; }
        public void setLambda(Double lambda) { this.lambda = lambda; }
        public List<String> getExcludedEquipment() { return excludedEquipment; }
        public void setExcludedEquipment(List<String> excludedEquipment) { this.excludedEquipment = excludedEquipment; }
        public List<String> getExcludedMuscles() { return excludedMuscles; }
        public void setExcludedMuscles(List<String> excludedMuscles) { this.excludedMuscles = excludedMuscles; }
    }

    public static class NutritionRecommendRequest {
        private String goal; // weight_loss, maintenance, muscle_gain
        private String diet; // none, vegetarian, vegan, halal, gluten_free
        @Min(1) @Max(20)
        private Integer topN = 5;
        private List<String> excludedCategories = List.of();

        public String getGoal() { return goal; }
        public void setGoal(String goal) { this.goal = goal; }
        public String getDiet() { return diet; }
        public void setDiet(String diet) { this.diet = diet; }
        public Integer getTopN() { return topN; }
        public void setTopN(Integer topN) { this.topN = topN; }
        public List<String> getExcludedCategories() { return excludedCategories; }
        public void setExcludedCategories(List<String> excludedCategories) { this.excludedCategories = excludedCategories; }
    }

    public static class LifestyleAnalyzeRequest {
        @Min(10) @Max(100)
        private Integer age;
        @Min(0) @Max(24)
        private Double sleepDuration;
        @Min(0) @Max(10)
        private Integer qualityOfSleep;
        @Min(0) @Max(100)
        private Integer physicalActivityLevel;
        @Min(0) @Max(10)
        private Integer stressLevel;
        @Min(30) @Max(220)
        private Integer heartRate;
        @Min(0) @Max(100000)
        private Integer dailySteps;

        public Integer getAge() { return age; }
        public void setAge(Integer age) { this.age = age; }
        public Double getSleepDuration() { return sleepDuration; }
        public void setSleepDuration(Double sleepDuration) { this.sleepDuration = sleepDuration; }
        public Integer getQualityOfSleep() { return qualityOfSleep; }
        public void setQualityOfSleep(Integer qualityOfSleep) { this.qualityOfSleep = qualityOfSleep; }
        public Integer getPhysicalActivityLevel() { return physicalActivityLevel; }
        public void setPhysicalActivityLevel(Integer physicalActivityLevel) { this.physicalActivityLevel = physicalActivityLevel; }
        public Integer getStressLevel() { return stressLevel; }
        public void setStressLevel(Integer stressLevel) { this.stressLevel = stressLevel; }
        public Integer getHeartRate() { return heartRate; }
        public void setHeartRate(Integer heartRate) { this.heartRate = heartRate; }
        public Integer getDailySteps() { return dailySteps; }
        public void setDailySteps(Integer dailySteps) { this.dailySteps = dailySteps; }
    }

    // --- FastAPI Contract DTOs ---

    public static class ParsedRequestDto {
        private String intent;
        @JsonProperty("primary_muscles")
        private List<String> primaryMuscles = List.of();
        @JsonProperty("secondary_muscles")
        private List<String> secondaryMuscles = List.of();
        private List<String> equipment = List.of();
        @JsonProperty("excluded_equipment")
        private List<String> excludedEquipment = List.of();
        @JsonProperty("excluded_muscles")
        private List<String> excludedMuscles = List.of();
        private List<String> goals = List.of();
        private String level;
        private String category;
        @JsonProperty("force_type")
        private String forceType;
        private String mechanic;
        @JsonProperty("body_part")
        private String bodyPart;
        @JsonProperty("duration_minutes")
        private Integer durationMinutes;
        private String location;
        private String frequency;
        private List<String> exercises = List.of();
        private List<String> injuries = List.of();
        private List<String> preferences = List.of();
        private Map<String, List<String>> evidence = Map.of();
        @JsonProperty("intent_confidence")
        private Double intentConfidence;
        @JsonProperty("missing_information")
        private List<String> missingInformation = List.of();
        @JsonProperty("recommender_request")
        private String recommenderRequest;

        public String getIntent() { return intent; }
        public void setIntent(String intent) { this.intent = intent; }
        public List<String> getPrimaryMuscles() { return primaryMuscles; }
        public void setPrimaryMuscles(List<String> primaryMuscles) { this.primaryMuscles = primaryMuscles; }
        public List<String> getSecondaryMuscles() { return secondaryMuscles; }
        public void setSecondaryMuscles(List<String> secondaryMuscles) { this.secondaryMuscles = secondaryMuscles; }
        public List<String> getEquipment() { return equipment; }
        public void setEquipment(List<String> equipment) { this.equipment = equipment; }
        public List<String> getExcludedEquipment() { return excludedEquipment; }
        public void setExcludedEquipment(List<String> excludedEquipment) { this.excludedEquipment = excludedEquipment; }
        public List<String> getExcludedMuscles() { return excludedMuscles; }
        public void setExcludedMuscles(List<String> excludedMuscles) { this.excludedMuscles = excludedMuscles; }
        public List<String> getGoals() { return goals; }
        public void setGoals(List<String> goals) { this.goals = goals; }
        public String getLevel() { return level; }
        public void setLevel(String level) { this.level = level; }
        public String getCategory() { return category; }
        public void setCategory(String category) { this.category = category; }
        public String getForceType() { return forceType; }
        public void setForceType(String forceType) { this.forceType = forceType; }
        public String getMechanic() { return mechanic; }
        public void setMechanic(String mechanic) { this.mechanic = mechanic; }
        public String getBodyPart() { return bodyPart; }
        public void setBodyPart(String bodyPart) { this.bodyPart = bodyPart; }
        public Integer getDurationMinutes() { return durationMinutes; }
        public void setDurationMinutes(Integer durationMinutes) { this.durationMinutes = durationMinutes; }
        public String getLocation() { return location; }
        public void setLocation(String location) { this.location = location; }
        public String getFrequency() { return frequency; }
        public void setFrequency(String frequency) { this.frequency = frequency; }
        public List<String> getExercises() { return exercises; }
        public void setExercises(List<String> exercises) { this.exercises = exercises; }
        public List<String> getInjuries() { return injuries; }
        public void setInjuries(List<String> injuries) { this.injuries = injuries; }
        public List<String> getPreferences() { return preferences; }
        public void setPreferences(List<String> preferences) { this.preferences = preferences; }
        public Map<String, List<String>> getEvidence() { return evidence; }
        public void setEvidence(Map<String, List<String>> evidence) { this.evidence = evidence; }
        public Double getIntentConfidence() { return intentConfidence; }
        public void setIntentConfidence(Double intentConfidence) { this.intentConfidence = intentConfidence; }
        public List<String> getMissingInformation() { return missingInformation; }
        public void setMissingInformation(List<String> missingInformation) { this.missingInformation = missingInformation; }
        public String getRecommenderRequest() { return recommenderRequest; }
        public void setRecommenderRequest(String recommenderRequest) { this.recommenderRequest = recommenderRequest; }
    }

    public static class ExerciseRecItemDto {
        @JsonProperty("exercise_id")
        private String exerciseId;
        private String name;
        private Double score;
        private String matched;
        private String description;
        @JsonProperty("image_url")
        private String imageUrl;

        public String getExerciseId() { return exerciseId; }
        public void setExerciseId(String exerciseId) { this.exerciseId = exerciseId; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public Double getScore() { return score; }
        public void setScore(Double score) { this.score = score; }
        public String getMatched() { return matched; }
        public void setMatched(String matched) { this.matched = matched; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public String getImageUrl() { return imageUrl; }
        public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
    }

    public static class ExerciseRecResponseDto {
        private String request;
        @JsonProperty("profile_id")
        private Integer profileId;
        @JsonProperty("top_n")
        private Integer topN;
        private Integer count;
        private List<ExerciseRecItemDto> recommendations = List.of();

        public String getRequest() { return request; }
        public void setRequest(String request) { this.request = request; }
        public Integer getProfileId() { return profileId; }
        public void setProfileId(Integer profileId) { this.profileId = profileId; }
        public Integer getTopN() { return topN; }
        public void setTopN(Integer topN) { this.topN = topN; }
        public Integer getCount() { return count; }
        public void setCount(Integer count) { this.count = count; }
        public List<ExerciseRecItemDto> getRecommendations() { return recommendations; }
        public void setRecommendations(List<ExerciseRecItemDto> recommendations) { this.recommendations = recommendations; }
    }

    public static class NutritionRecResponseDto {
        @JsonProperty("profile_id")
        private Integer profileId;
        private String goal;
        private Boolean inferred;
        private Integer count;
        private List<Map<String, Object>> items = List.of();

        public Integer getProfileId() { return profileId; }
        public void setProfileId(Integer profileId) { this.profileId = profileId; }
        public String getGoal() { return goal; }
        public void setGoal(String goal) { this.goal = goal; }
        public Boolean getInferred() { return inferred; }
        public void setInferred(Boolean inferred) { this.inferred = inferred; }
        public Integer getCount() { return count; }
        public void setCount(Integer count) { this.count = count; }
        public List<Map<String, Object>> getItems() { return items; }
        public void setItems(List<Map<String, Object>> items) { this.items = items; }
    }

    public static class LifestyleAnalyzeResponseDto {
        @JsonProperty("profile_id")
        private Integer profileId;
        private Integer cluster;
        private String label;
        private Double fit;
        private Double distance;
        private List<String> traits = List.of();
        private Map<String, Object> values = Map.of();
        @JsonProperty("cluster_summary")
        private Map<String, Object> clusterSummary = Map.of();
        private List<String> strengths = List.of();
        private List<String> risks = List.of();
        private List<String> advice = List.of();
        private List<Map<String, Object>> neighbors = List.of();

        public Integer getProfileId() { return profileId; }
        public void setProfileId(Integer profileId) { this.profileId = profileId; }
        public Integer getCluster() { return cluster; }
        public void setCluster(Integer cluster) { this.cluster = cluster; }
        public String getLabel() { return label; }
        public void setLabel(String label) { this.label = label; }
        public Double getFit() { return fit; }
        public void setFit(Double fit) { this.fit = fit; }
        public Double getDistance() { return distance; }
        public void setDistance(Double distance) { this.distance = distance; }
        public List<String> getTraits() { return traits; }
        public void setTraits(List<String> traits) { this.traits = traits; }
        public Map<String, Object> getValues() { return values; }
        public void setValues(Map<String, Object> values) { this.values = values; }
        public Map<String, Object> getClusterSummary() { return clusterSummary; }
        public void setClusterSummary(Map<String, Object> clusterSummary) { this.clusterSummary = clusterSummary; }
        public List<String> getStrengths() { return strengths; }
        public void setStrengths(List<String> strengths) { this.strengths = strengths; }
        public List<String> getRisks() { return risks; }
        public void setRisks(List<String> risks) { this.risks = risks; }
        public List<String> getAdvice() { return advice; }
        public void setAdvice(List<String> advice) { this.advice = advice; }
        public List<Map<String, Object>> getNeighbors() { return neighbors; }
        public void setNeighbors(List<Map<String, Object>> neighbors) { this.neighbors = neighbors; }
    }

    public record CoachResponseDto(
            String reply,
            ParsedRequestDto parsed,
            List<ExerciseRecItemDto> recommendations,
            LocalDateTime timestamp
    ) {}

    public record ChatMessageDto(
            Long id,
            String sender,
            String message,
            String parsedIntent,
            String parsedJson,
            String recommendationsJson,
            LocalDateTime createdAt
    ) {}
}
