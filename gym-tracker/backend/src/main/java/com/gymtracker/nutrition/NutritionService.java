package com.gymtracker.nutrition;

import com.gymtracker.food.FoodCatalogService;
import com.gymtracker.model.User;
import jakarta.validation.constraints.NotBlank;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class NutritionService {

    private final FoodItemRepository foodItemRepository;
    private final NutritionPlanRepository nutritionPlanRepository;
    private final FoodCatalogService foodCatalogService;

    public NutritionService(FoodItemRepository foodItemRepository,
                            NutritionPlanRepository nutritionPlanRepository,
                            FoodCatalogService foodCatalogService) {
        this.foodItemRepository = foodItemRepository;
        this.nutritionPlanRepository = nutritionPlanRepository;
        this.foodCatalogService = foodCatalogService;
    }

    @Transactional(readOnly = true)
    public List<FoodItem> getFoods(User user, String category, String search) {
        return foodCatalogService.listLegacy(user, category, search);
    }

    @Transactional(readOnly = true)
    public List<NutritionPlanDto> getUserPlans(User user) {
        return nutritionPlanRepository.findByUserIdOrderByCreatedAtDesc(user.getId())
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional
    public NutritionPlanDto createPlan(User user, NutritionPlanDto dto) {
        NutritionPlan plan = new NutritionPlan();
        plan.setUser(user);
        plan.setTitle(dto.getTitle().trim());
        plan.setGoal(dto.getGoal().trim());
        plan.setDiet(dto.getDiet());
        plan.setDailyCalories(dto.getDailyCalories());
        plan.setNotes(dto.getNotes());
        plan.setPlanType(dto.getPlanType() != null && !dto.getPlanType().isBlank() ? dto.getPlanType() : "MANUAL");
        plan.setDaysCount(dto.getDaysCount() != null ? dto.getDaysCount() : 1);

        if (dto.getMeals() != null) {
            for (MealItemDto mDto : dto.getMeals()) {
                MealItem item = new MealItem();
                if (mDto.getFoodSlug() != null && !mDto.getFoodSlug().isBlank()) {
                    foodItemRepository.findBySlug(mDto.getFoodSlug())
                            .filter(food -> food.getSourceType() != FoodSourceType.CUSTOM
                                    || (food.getOwnerUserId() != null && food.getOwnerUserId().equals(user.getId())))
                            .ifPresent(item::setFoodItem);
                }
                item.setFoodSlug(mDto.getFoodSlug());
                item.setFoodName(mDto.getFoodName());
                item.setCategory(mDto.getCategory());
                item.setMealType(mDto.getMealType() != null ? mDto.getMealType() : "SNACK");
                item.setDayIndex(mDto.getDayIndex() != null && mDto.getDayIndex() >= 1 ? mDto.getDayIndex() : 1);
                item.setServings(mDto.getServings() != null ? mDto.getServings() : 1.0);
                item.setKcal(mDto.getKcal());
                item.setProteinG(mDto.getProteinG());
                item.setCarbsG(mDto.getCarbsG());
                item.setFatG(mDto.getFatG());
                item.setScore(mDto.getScore());
                item.setMatchedReason(mDto.getMatchedReason());
                plan.addMealItem(item);
            }
        }
        int computedDays = plan.getMealItems().stream()
                .mapToInt(MealItem::getDayIndex)
                .max()
                .orElse(1);
        if (dto.getDaysCount() == null) {
            plan.setDaysCount(computedDays);
        }
        return toDto(nutritionPlanRepository.save(plan));
    }

    @Transactional
    public void deletePlan(User user, Long id) {
        NutritionPlan plan = nutritionPlanRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Nutrition plan not found: " + id));
        if (!plan.getUser().getId().equals(user.getId())) {
            throw new SecurityException("Unauthorized access to nutrition plan");
        }
        nutritionPlanRepository.delete(plan);
    }

    private NutritionPlanDto toDto(NutritionPlan plan) {
        NutritionPlanDto dto = new NutritionPlanDto();
        dto.setId(plan.getId());
        dto.setTitle(plan.getTitle());
        dto.setGoal(plan.getGoal());
        dto.setDiet(plan.getDiet());
        dto.setDailyCalories(plan.getDailyCalories());
        dto.setNotes(plan.getNotes());
        dto.setPlanType(plan.getPlanType());
        dto.setDaysCount(plan.getDaysCount());
        dto.setCreatedAt(plan.getCreatedAt());
        dto.setMeals(plan.getMealItems().stream().map(m -> {
            MealItemDto mDto = new MealItemDto();
            mDto.setId(m.getId());
            mDto.setFoodSlug(m.getFoodSlug());
            mDto.setFoodName(m.getFoodName());
            mDto.setCategory(m.getCategory());
            mDto.setMealType(m.getMealType());
            mDto.setDayIndex(m.getDayIndex());
            mDto.setServings(m.getServings());
            mDto.setKcal(m.getKcal());
            mDto.setProteinG(m.getProteinG());
            mDto.setCarbsG(m.getCarbsG());
            mDto.setFatG(m.getFatG());
            mDto.setScore(m.getScore());
            mDto.setMatchedReason(m.getMatchedReason());
            return mDto;
        }).toList());
        return dto;
    }

    public static class NutritionPlanDto {
        private Long id;
        @NotBlank(message = "Title is required")
        private String title;
        @NotBlank(message = "Goal is required")
        private String goal;
        private String diet;
        private Integer dailyCalories;
        private String notes;
        private String planType;
        private Integer daysCount;
        private List<MealItemDto> meals;
        private LocalDateTime createdAt;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getTitle() { return title; }
        public void setTitle(String title) { this.title = title; }
        public String getGoal() { return goal; }
        public void setGoal(String goal) { this.goal = goal; }
        public String getDiet() { return diet; }
        public void setDiet(String diet) { this.diet = diet; }
        public Integer getDailyCalories() { return dailyCalories; }
        public void setDailyCalories(Integer dailyCalories) { this.dailyCalories = dailyCalories; }
        public String getNotes() { return notes; }
        public void setNotes(String notes) { this.notes = notes; }
        public String getPlanType() { return planType; }
        public void setPlanType(String planType) { this.planType = planType; }
        public Integer getDaysCount() { return daysCount; }
        public void setDaysCount(Integer daysCount) { this.daysCount = daysCount; }
        public List<MealItemDto> getMeals() { return meals; }
        public void setMeals(List<MealItemDto> meals) { this.meals = meals; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    }

    public static class MealItemDto {
        private Long id;
        private String foodSlug;
        @NotBlank(message = "Food name is required")
        private String foodName;
        private String category;
        private String mealType;
        private Integer dayIndex;
        private Double servings;
        private Double kcal;
        private Double proteinG;
        private Double carbsG;
        private Double fatG;
        private Double score;
        private String matchedReason;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public String getFoodSlug() { return foodSlug; }
        public void setFoodSlug(String foodSlug) { this.foodSlug = foodSlug; }
        public String getFoodName() { return foodName; }
        public void setFoodName(String foodName) { this.foodName = foodName; }
        public String getCategory() { return category; }
        public void setCategory(String category) { this.category = category; }
        public String getMealType() { return mealType; }
        public void setMealType(String mealType) { this.mealType = mealType; }
        public Integer getDayIndex() { return dayIndex; }
        public void setDayIndex(Integer dayIndex) { this.dayIndex = dayIndex; }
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
}
