package com.gymtracker.foodtracking;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public class RecommendationEntry {

    @NotNull(message = "Recommended meal item id is required")
    private Long mealItemId;

    @NotNull(message = "Food id is required")
    private Long foodId;

    @NotNull(message = "Quantity is required")
    @DecimalMin(value = "0.000001", message = "Quantity must be greater than zero")
    @DecimalMax(value = "999999999.999999", message = "Quantity is too high")
    private BigDecimal quantity;

    @NotBlank(message = "Unit is required")
    private String unit;

    public Long getMealItemId() { return mealItemId; }
    public void setMealItemId(Long mealItemId) { this.mealItemId = mealItemId; }
    public Long getFoodId() { return foodId; }
    public void setFoodId(Long foodId) { this.foodId = foodId; }
    public BigDecimal getQuantity() { return quantity; }
    public void setQuantity(BigDecimal quantity) { this.quantity = quantity; }
    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }
}
