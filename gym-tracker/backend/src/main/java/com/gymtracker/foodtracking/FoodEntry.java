package com.gymtracker.foodtracking;

import com.gymtracker.nutrition.FoodItem;
import com.gymtracker.nutrition.NutritionBasis;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "food_entries")
public class FoodEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "meal_log_id", nullable = false)
    private MealLog mealLog;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "food_id")
    private FoodItem foodItem;

    @Column(name = "food_name_snapshot", nullable = false, length = 255)
    private String foodNameSnapshot;

    @Column(nullable = false, precision = 18, scale = 6)
    private BigDecimal quantity;

    @Column(nullable = false, length = 30)
    private String unit;

    @Column(name = "original_quantity", precision = 18, scale = 6)
    private BigDecimal originalQuantity;

    @Column(name = "original_unit", length = 30)
    private String originalUnit;

    @Enumerated(EnumType.STRING)
    @Column(name = "nutrition_basis", nullable = false, length = 30)
    private NutritionBasis nutritionBasis = NutritionBasis.UNKNOWN;

    @Column(precision = 18, scale = 6)
    private BigDecimal calories;

    @Column(name = "protein_g", precision = 18, scale = 6)
    private BigDecimal proteinG;

    @Column(name = "carbohydrates_g", precision = 18, scale = 6)
    private BigDecimal carbohydratesG;

    @Column(name = "fat_g", precision = 18, scale = 6)
    private BigDecimal fatG;

    @Column(name = "fiber_g", precision = 18, scale = 6)
    private BigDecimal fiberG;

    @Column(name = "sugar_g", precision = 18, scale = 6)
    private BigDecimal sugarG;

    @Column(name = "saturated_fat_g", precision = 18, scale = 6)
    private BigDecimal saturatedFatG;

    @Column(name = "sodium_mg", precision = 18, scale = 6)
    private BigDecimal sodiumMg;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "nutrition_snapshot", nullable = false, columnDefinition = "jsonb")
    private String nutritionSnapshot;

    @Column(name = "source_meal_item_id")
    private Long sourceMealItemId;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(nullable = false)
    private LocalDateTime updatedAt = LocalDateTime.now();

    @Version
    private Long version = 0L;

    @PrePersist
    public void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        if (createdAt == null) createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    public void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public MealLog getMealLog() { return mealLog; }
    public void setMealLog(MealLog mealLog) { this.mealLog = mealLog; }
    public FoodItem getFoodItem() { return foodItem; }
    public void setFoodItem(FoodItem foodItem) { this.foodItem = foodItem; }
    public String getFoodNameSnapshot() { return foodNameSnapshot; }
    public void setFoodNameSnapshot(String foodNameSnapshot) { this.foodNameSnapshot = foodNameSnapshot; }
    public BigDecimal getQuantity() { return quantity; }
    public void setQuantity(BigDecimal quantity) { this.quantity = quantity; }
    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }
    public BigDecimal getOriginalQuantity() { return originalQuantity; }
    public void setOriginalQuantity(BigDecimal originalQuantity) { this.originalQuantity = originalQuantity; }
    public String getOriginalUnit() { return originalUnit; }
    public void setOriginalUnit(String originalUnit) { this.originalUnit = originalUnit; }
    public NutritionBasis getNutritionBasis() { return nutritionBasis; }
    public void setNutritionBasis(NutritionBasis nutritionBasis) { this.nutritionBasis = nutritionBasis; }
    public BigDecimal getCalories() { return calories; }
    public void setCalories(BigDecimal calories) { this.calories = calories; }
    public BigDecimal getProteinG() { return proteinG; }
    public void setProteinG(BigDecimal proteinG) { this.proteinG = proteinG; }
    public BigDecimal getCarbohydratesG() { return carbohydratesG; }
    public void setCarbohydratesG(BigDecimal carbohydratesG) { this.carbohydratesG = carbohydratesG; }
    public BigDecimal getFatG() { return fatG; }
    public void setFatG(BigDecimal fatG) { this.fatG = fatG; }
    public BigDecimal getFiberG() { return fiberG; }
    public void setFiberG(BigDecimal fiberG) { this.fiberG = fiberG; }
    public BigDecimal getSugarG() { return sugarG; }
    public void setSugarG(BigDecimal sugarG) { this.sugarG = sugarG; }
    public BigDecimal getSaturatedFatG() { return saturatedFatG; }
    public void setSaturatedFatG(BigDecimal saturatedFatG) { this.saturatedFatG = saturatedFatG; }
    public BigDecimal getSodiumMg() { return sodiumMg; }
    public void setSodiumMg(BigDecimal sodiumMg) { this.sodiumMg = sodiumMg; }
    public String getNutritionSnapshot() { return nutritionSnapshot; }
    public void setNutritionSnapshot(String nutritionSnapshot) { this.nutritionSnapshot = nutritionSnapshot; }
    public Long getSourceMealItemId() { return sourceMealItemId; }
    public void setSourceMealItemId(Long sourceMealItemId) { this.sourceMealItemId = sourceMealItemId; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public Long getVersion() { return version; }
    public void setVersion(Long version) { this.version = version; }
}
