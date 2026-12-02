package com.gymtracker.nutrition;

import jakarta.persistence.*;

@Entity
@Table(name = "meal_items")
public class MealItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nutrition_plan_id", nullable = false)
    private NutritionPlan nutritionPlan;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "food_item_id")
    private FoodItem foodItem;

    private String foodSlug;

    @Column(nullable = false)
    private String foodName;

    private String category;

    @Column(nullable = false, length = 50)
    private String mealType = "SNACK";

    @Column(nullable = false)
    private Integer dayIndex = 1;

    @Column(nullable = false)
    private Double servings = 1.0;

    private Double kcal;
    @Column(name = "protein_g")
    private Double proteinG;
    @Column(name = "carbs_g")
    private Double carbsG;
    @Column(name = "fat_g")
    private Double fatG;
    private Double score;

    @Column(length = 500)
    private String matchedReason;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public NutritionPlan getNutritionPlan() { return nutritionPlan; }
    public void setNutritionPlan(NutritionPlan nutritionPlan) { this.nutritionPlan = nutritionPlan; }
    public FoodItem getFoodItem() { return foodItem; }
    public void setFoodItem(FoodItem foodItem) { this.foodItem = foodItem; }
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
