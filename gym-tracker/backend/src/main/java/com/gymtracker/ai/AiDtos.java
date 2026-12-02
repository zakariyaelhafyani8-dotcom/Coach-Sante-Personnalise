package com.gymtracker.ai;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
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

    public static class NutritionPlanGenerateRequest {
        @Pattern(regexp = "^(daily|weekly)$")
        private String planType = "daily"; // daily | weekly
        @Min(1) @Max(7)
        private Integer days;
        private String goal; // weight_loss, maintenance, muscle_gain
        private String diet; // none, vegetarian, vegan, halal, gluten_free
        @Min(3) @Max(4)
        private Integer mealsPerDay = 4;
        @Min(1100) @Max(5000)
        private Integer dailyCalories;
        private List<String> excludedCategories = List.of();
        @Min(0)
        private Long seed;

        public String getPlanType() { return planType; }
        public void setPlanType(String planType) { this.planType = planType; }
        public Integer getDays() { return days; }
        public void setDays(Integer days) { this.days = days; }
        public String getGoal() { return goal; }
        public void setGoal(String goal) { this.goal = goal; }
        public String getDiet() { return diet; }
        public void setDiet(String diet) { this.diet = diet; }
        public Integer getMealsPerDay() { return mealsPerDay; }
        public void setMealsPerDay(Integer mealsPerDay) { this.mealsPerDay = mealsPerDay; }
        public Integer getDailyCalories() { return dailyCalories; }
        public void setDailyCalories(Integer dailyCalories) { this.dailyCalories = dailyCalories; }
        public List<String> getExcludedCategories() { return excludedCategories; }
        public void setExcludedCategories(List<String> excludedCategories) { this.excludedCategories = excludedCategories; }
        public Long getSeed() { return seed; }
        public void setSeed(Long seed) { this.seed = seed; }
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

    public static class NutritionPlanRecResponseDto {
        @JsonAlias("generator_version")
        private String generatorVersion;
        @JsonAlias("plan_type")
        private String planType;
        @JsonAlias("days_count")
        private Integer daysCount;
        private String title;
        @JsonAlias("profile_id")
        private Integer profileId;
        private String goal;
        private Boolean inferred;
        private String diet;
        private Long seed;
        @JsonAlias("target_daily_calories")
        private Integer targetDailyCalories;
        @JsonAlias("target_macros")
        private NutritionMacrosDto targetMacros;
        @JsonAlias("average_daily_calories")
        private Double averageDailyCalories;
        @JsonAlias("average_macros")
        private NutritionMacrosDto averageMacros;
        private List<NutritionDayRecDto> days = List.of();
        private List<String> assumptions = List.of();

        public String getGeneratorVersion() { return generatorVersion; }
        public void setGeneratorVersion(String generatorVersion) { this.generatorVersion = generatorVersion; }
        public String getPlanType() { return planType; }
        public void setPlanType(String planType) { this.planType = planType; }
        public Integer getDaysCount() { return daysCount; }
        public void setDaysCount(Integer daysCount) { this.daysCount = daysCount; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public Integer getProfileId() { return profileId; }
        public void setProfileId(Integer profileId) { this.profileId = profileId; }
        public String getGoal() { return goal; }
        public void setGoal(String goal) { this.goal = goal; }
        public Boolean getInferred() { return inferred; }
        public void setInferred(Boolean inferred) { this.inferred = inferred; }
        public String getDiet() { return diet; }
        public void setDiet(String diet) { this.diet = diet; }
        public Long getSeed() { return seed; }
        public void setSeed(Long seed) { this.seed = seed; }
        public Integer getTargetDailyCalories() { return targetDailyCalories; }
        public void setTargetDailyCalories(Integer targetDailyCalories) { this.targetDailyCalories = targetDailyCalories; }
        public NutritionMacrosDto getTargetMacros() { return targetMacros; }
        public void setTargetMacros(NutritionMacrosDto targetMacros) { this.targetMacros = targetMacros; }
        public Double getAverageDailyCalories() { return averageDailyCalories; }
        public void setAverageDailyCalories(Double averageDailyCalories) { this.averageDailyCalories = averageDailyCalories; }
        public NutritionMacrosDto getAverageMacros() { return averageMacros; }
        public void setAverageMacros(NutritionMacrosDto averageMacros) { this.averageMacros = averageMacros; }
        public List<NutritionDayRecDto> getDays() { return days; }
        public void setDays(List<NutritionDayRecDto> days) { this.days = days; }
        public List<String> getAssumptions() { return assumptions; }
        public void setAssumptions(List<String> assumptions) { this.assumptions = assumptions; }
    }

    public static class NutritionMacrosDto {
        @JsonAlias("protein_g")
        private Double proteinG;
        @JsonAlias("carbs_g")
        private Double carbsG;
        @JsonAlias("fat_g")
        private Double fatG;

        public Double getProteinG() { return proteinG; }
        public void setProteinG(Double proteinG) { this.proteinG = proteinG; }
        public Double getCarbsG() { return carbsG; }
        public void setCarbsG(Double carbsG) { this.carbsG = carbsG; }
        public Double getFatG() { return fatG; }
        public void setFatG(Double fatG) { this.fatG = fatG; }
    }

    public static class NutritionDayRecDto {
        @JsonAlias("day_index")
        private Integer dayIndex;
        @JsonAlias("day_name")
        private String dayName;
        @JsonAlias("total_kcal")
        private Double totalKcal;
        @JsonAlias("total_protein_g")
        private Double totalProteinG;
        @JsonAlias("total_carbs_g")
        private Double totalCarbsG;
        @JsonAlias("total_fat_g")
        private Double totalFatG;
        private List<NutritionMealRecDto> meals = List.of();

        public Integer getDayIndex() { return dayIndex; }
        public void setDayIndex(Integer dayIndex) { this.dayIndex = dayIndex; }
        public String getDayName() { return dayName; }
        public void setDayName(String dayName) { this.dayName = dayName; }
        public Double getTotalKcal() { return totalKcal; }
        public void setTotalKcal(Double totalKcal) { this.totalKcal = totalKcal; }
        public Double getTotalProteinG() { return totalProteinG; }
        public void setTotalProteinG(Double totalProteinG) { this.totalProteinG = totalProteinG; }
        public Double getTotalCarbsG() { return totalCarbsG; }
        public void setTotalCarbsG(Double totalCarbsG) { this.totalCarbsG = totalCarbsG; }
        public Double getTotalFatG() { return totalFatG; }
        public void setTotalFatG(Double totalFatG) { this.totalFatG = totalFatG; }
        public List<NutritionMealRecDto> getMeals() { return meals; }
        public void setMeals(List<NutritionMealRecDto> meals) { this.meals = meals; }
    }

    public static class NutritionMealRecDto {
        @JsonAlias("meal_type")
        private String mealType;
        @JsonAlias("food_slug")
        private String foodSlug;
        @JsonAlias("food_name")
        private String foodName;
        private String category;
        @JsonAlias("serving_label")
        private String servingLabel;
        @JsonAlias("serving_g")
        private Double servingG;
        private Double servings;
        private Double kcal;
        @JsonAlias("protein_g")
        private Double proteinG;
        @JsonAlias("carbs_g")
        private Double carbsG;
        @JsonAlias("fat_g")
        private Double fatG;
        private Double score;
        @JsonAlias("matched_reason")
        private String matchedReason;

        public String getMealType() { return mealType; }
        public void setMealType(String mealType) { this.mealType = mealType; }
        public String getFoodSlug() { return foodSlug; }
        public void setFoodSlug(String foodSlug) { this.foodSlug = foodSlug; }
        public String getFoodName() { return foodName; }
        public void setFoodName(String foodName) { this.foodName = foodName; }
        public String getCategory() { return category; }
        public void setCategory(String category) { this.category = category; }
        public String getServingLabel() { return servingLabel; }
        public void setServingLabel(String servingLabel) { this.servingLabel = servingLabel; }
        public Double getServingG() { return servingG; }
        public void setServingG(Double servingG) { this.servingG = servingG; }
        public Double getServings() { return servings; }
        public void setServings(Double servings) { this.servings = servings; }
        public Double getKcal() { return kcal; }
        public void setKcal(Double kcal) { this.kcal = kcal; }
        public Double getProteinG() { return proteinG; }
        public void setProteinG(Double proteinG) { this.proteinG = proteinG; }
        public Double getCarbsG() { return carbsG; }
        public void setCarbsG(Double carbsG) { this.carbsG = carbsG; }
        public Double getFatG() { return fatG; }
        public void setFatG(Double fatG) { this.fatG = fatG; }
        public Double getScore() { return score; }
        public void setScore(Double score) { this.score = score; }
        public String getMatchedReason() { return matchedReason; }
        public void setMatchedReason(String matchedReason) { this.matchedReason = matchedReason; }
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

    // --- Workout program generation ---

    public static class ProgramRequestDto {
        @NotBlank(message = "Program request is required")
        private String request;
        private String goal;
        private String experienceLevel;
        @Min(1) @Max(7)
        private Integer daysPerWeek = 3;
        @Min(20) @Max(180)
        private Integer sessionDurationMinutes = 60;
        @Min(1) @Max(12)
        private Integer weeks = 4;
        @Min(2) @Max(10)
        private Integer exercisesPerDay;
        private String split;
        private List<String> equipmentAvailable = List.of();
        private List<String> excludedEquipment = List.of();
        private List<String> excludedMuscles = List.of();
        @Min(0)
        private Long seed;

        public String getRequest() { return request; }
        public void setRequest(String request) { this.request = request; }
        public String getGoal() { return goal; }
        public void setGoal(String goal) { this.goal = goal; }
        public String getExperienceLevel() { return experienceLevel; }
        public void setExperienceLevel(String experienceLevel) { this.experienceLevel = experienceLevel; }
        public Integer getDaysPerWeek() { return daysPerWeek; }
        public void setDaysPerWeek(Integer daysPerWeek) { this.daysPerWeek = daysPerWeek; }
        public Integer getSessionDurationMinutes() { return sessionDurationMinutes; }
        public void setSessionDurationMinutes(Integer sessionDurationMinutes) { this.sessionDurationMinutes = sessionDurationMinutes; }
        public Integer getWeeks() { return weeks; }
        public void setWeeks(Integer weeks) { this.weeks = weeks; }
        public Integer getExercisesPerDay() { return exercisesPerDay; }
        public void setExercisesPerDay(Integer exercisesPerDay) { this.exercisesPerDay = exercisesPerDay; }
        public String getSplit() { return split; }
        public void setSplit(String split) { this.split = split; }
        public List<String> getEquipmentAvailable() { return equipmentAvailable; }
        public void setEquipmentAvailable(List<String> equipmentAvailable) { this.equipmentAvailable = equipmentAvailable; }
        public List<String> getExcludedEquipment() { return excludedEquipment; }
        public void setExcludedEquipment(List<String> excludedEquipment) { this.excludedEquipment = excludedEquipment; }
        public List<String> getExcludedMuscles() { return excludedMuscles; }
        public void setExcludedMuscles(List<String> excludedMuscles) { this.excludedMuscles = excludedMuscles; }
        public Long getSeed() { return seed; }
        public void setSeed(Long seed) { this.seed = seed; }
    }

    public static class ProgramExerciseDto {
        @JsonProperty("exercise_id")
        private String exerciseId;
        private String name;
        private String description;
        @JsonProperty("image_url")
        private String imageUrl;
        @JsonProperty("order_index")
        private Integer orderIndex;
        @JsonProperty("primary_muscles")
        private List<String> primaryMuscles = List.of();
        @JsonProperty("secondary_muscles")
        private List<String> secondaryMuscles = List.of();
        private String equipment;
        private String level;
        @JsonProperty("is_compound")
        private Boolean isCompound;
        private Integer sets;
        @JsonProperty("reps_min")
        private Integer repsMin;
        @JsonProperty("reps_max")
        private Integer repsMax;
        private Integer rir;
        @JsonProperty("rest_seconds")
        private Integer restSeconds;
        private String tempo;
        @JsonProperty("progression_note")
        private String progressionNote;
        private String matched;

        public String getExerciseId() { return exerciseId; }
        public void setExerciseId(String exerciseId) { this.exerciseId = exerciseId; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public String getDescription() { return description; }
        public void setDescription(String description) { this.description = description; }
        public String getImageUrl() { return imageUrl; }
        public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
        public Integer getOrderIndex() { return orderIndex; }
        public void setOrderIndex(Integer orderIndex) { this.orderIndex = orderIndex; }
        public List<String> getPrimaryMuscles() { return primaryMuscles; }
        public void setPrimaryMuscles(List<String> primaryMuscles) { this.primaryMuscles = primaryMuscles; }
        public List<String> getSecondaryMuscles() { return secondaryMuscles; }
        public void setSecondaryMuscles(List<String> secondaryMuscles) { this.secondaryMuscles = secondaryMuscles; }
        public String getEquipment() { return equipment; }
        public void setEquipment(String equipment) { this.equipment = equipment; }
        public String getLevel() { return level; }
        public void setLevel(String level) { this.level = level; }
        public Boolean getIsCompound() { return isCompound; }
        public void setIsCompound(Boolean isCompound) { this.isCompound = isCompound; }
        public Integer getSets() { return sets; }
        public void setSets(Integer sets) { this.sets = sets; }
        public Integer getRepsMin() { return repsMin; }
        public void setRepsMin(Integer repsMin) { this.repsMin = repsMin; }
        public Integer getRepsMax() { return repsMax; }
        public void setRepsMax(Integer repsMax) { this.repsMax = repsMax; }
        public Integer getRir() { return rir; }
        public void setRir(Integer rir) { this.rir = rir; }
        public Integer getRestSeconds() { return restSeconds; }
        public void setRestSeconds(Integer restSeconds) { this.restSeconds = restSeconds; }
        public String getTempo() { return tempo; }
        public void setTempo(String tempo) { this.tempo = tempo; }
        public String getProgressionNote() { return progressionNote; }
        public void setProgressionNote(String progressionNote) { this.progressionNote = progressionNote; }
        public String getMatched() { return matched; }
        public void setMatched(String matched) { this.matched = matched; }
    }

    public static class ProgramDayDto {
        @JsonProperty("day_index")
        private Integer dayIndex;
        private String name;
        @JsonProperty("focus_muscles")
        private List<String> focusMuscles = List.of();
        @JsonProperty("estimated_duration_minutes")
        private Integer estimatedDurationMinutes;
        private List<ProgramExerciseDto> exercises = List.of();

        public Integer getDayIndex() { return dayIndex; }
        public void setDayIndex(Integer dayIndex) { this.dayIndex = dayIndex; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public List<String> getFocusMuscles() { return focusMuscles; }
        public void setFocusMuscles(List<String> focusMuscles) { this.focusMuscles = focusMuscles; }
        public Integer getEstimatedDurationMinutes() { return estimatedDurationMinutes; }
        public void setEstimatedDurationMinutes(Integer estimatedDurationMinutes) { this.estimatedDurationMinutes = estimatedDurationMinutes; }
        public List<ProgramExerciseDto> getExercises() { return exercises; }
        public void setExercises(List<ProgramExerciseDto> exercises) { this.exercises = exercises; }
    }

    public static class ProgressionRuleDto {
        private String type;
        private Integer weeks;
        @JsonProperty("deload_week")
        private Integer deloadWeek;
        @JsonProperty("weekly_load_increment_pct")
        private Double weeklyLoadIncrementPct;
        @JsonProperty("weekly_set_increment")
        private Integer weeklySetIncrement;
        private String reassessment;

        public String getType() { return type; }
        public void setType(String type) { this.type = type; }
        public Integer getWeeks() { return weeks; }
        public void setWeeks(Integer weeks) { this.weeks = weeks; }
        public Integer getDeloadWeek() { return deloadWeek; }
        public void setDeloadWeek(Integer deloadWeek) { this.deloadWeek = deloadWeek; }
        public Double getWeeklyLoadIncrementPct() { return weeklyLoadIncrementPct; }
        public void setWeeklyLoadIncrementPct(Double weeklyLoadIncrementPct) { this.weeklyLoadIncrementPct = weeklyLoadIncrementPct; }
        public Integer getWeeklySetIncrement() { return weeklySetIncrement; }
        public void setWeeklySetIncrement(Integer weeklySetIncrement) { this.weeklySetIncrement = weeklySetIncrement; }
        public String getReassessment() { return reassessment; }
        public void setReassessment(String reassessment) { this.reassessment = reassessment; }
    }

    public static class ProgramTemplateDto {
        @JsonProperty("generator_version")
        private String generatorVersion;
        private String title;
        private String goal;
        @JsonProperty("experience_level")
        private String experienceLevel;
        private String split;
        @JsonProperty("days_per_week")
        private Integer daysPerWeek;
        private Integer weeks;
        private Long seed;
        private List<ProgramDayDto> sessions = List.of();
        @JsonProperty("weekly_volume_sets")
        private Map<String, Integer> weeklyVolumeSets = Map.of();
        private ProgressionRuleDto progression;
        private List<String> assumptions = List.of();

        public String getGeneratorVersion() { return generatorVersion; }
        public void setGeneratorVersion(String generatorVersion) { this.generatorVersion = generatorVersion; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getGoal() { return goal; }
        public void setGoal(String goal) { this.goal = goal; }
        public String getExperienceLevel() { return experienceLevel; }
        public void setExperienceLevel(String experienceLevel) { this.experienceLevel = experienceLevel; }
        public String getSplit() { return split; }
        public void setSplit(String split) { this.split = split; }
        public Integer getDaysPerWeek() { return daysPerWeek; }
        public void setDaysPerWeek(Integer daysPerWeek) { this.daysPerWeek = daysPerWeek; }
        public Integer getWeeks() { return weeks; }
        public void setWeeks(Integer weeks) { this.weeks = weeks; }
        public Long getSeed() { return seed; }
        public void setSeed(Long seed) { this.seed = seed; }
        public List<ProgramDayDto> getSessions() { return sessions; }
        public void setSessions(List<ProgramDayDto> sessions) { this.sessions = sessions; }
        public Map<String, Integer> getWeeklyVolumeSets() { return weeklyVolumeSets; }
        public void setWeeklyVolumeSets(Map<String, Integer> weeklyVolumeSets) { this.weeklyVolumeSets = weeklyVolumeSets; }
        public ProgressionRuleDto getProgression() { return progression; }
        public void setProgression(ProgressionRuleDto progression) { this.progression = progression; }
        public List<String> getAssumptions() { return assumptions; }
        public void setAssumptions(List<String> assumptions) { this.assumptions = assumptions; }
    }
}
