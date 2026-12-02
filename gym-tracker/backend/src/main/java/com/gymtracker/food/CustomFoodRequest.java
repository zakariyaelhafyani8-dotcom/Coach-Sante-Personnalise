package com.gymtracker.food;

import com.gymtracker.nutrition.NutritionBasis;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class CustomFoodRequest {

    @NotBlank(message = "Name is required")
    @Size(max = 255, message = "Name must be at most 255 characters")
    private String name;

    @Size(max = 2000)
    private String description;

    @Size(max = 255)
    private String brand;

    @Pattern(regexp = "[0-9]{8,14}", message = "Barcode must be an 8 to 14 digit EAN/UPC")
    private String barcode;

    @Size(max = 50)
    private String category = "OTHER";

    @NotBlank(message = "Reference unit is required")
    @Pattern(regexp = "g|ml", message = "Reference unit must be g or ml")
    private String referenceUnit = "g";

    @NotNull(message = "Nutrition basis is required")
    private NutritionBasis nutritionBasis = NutritionBasis.UNKNOWN;

    @DecimalMin(value = "0", message = "Calories cannot be negative")
    @DecimalMax(value = "10000", message = "Calories are too high")
    private Double calories;

    @DecimalMin(value = "0", message = "Protein cannot be negative")
    @DecimalMax(value = "1000", message = "Protein is too high")
    private Double proteinG;

    @DecimalMin(value = "0", message = "Carbohydrates cannot be negative")
    @DecimalMax(value = "1000", message = "Carbohydrates are too high")
    private Double carbohydratesG;

    @DecimalMin(value = "0", message = "Fat cannot be negative")
    @DecimalMax(value = "1000", message = "Fat is too high")
    private Double fatG;

    @DecimalMin(value = "0", message = "Fiber cannot be negative")
    @DecimalMax(value = "1000", message = "Fiber is too high")
    private Double fiberG;

    @DecimalMin(value = "0", message = "Sugar cannot be negative")
    @DecimalMax(value = "1000", message = "Sugar is too high")
    private Double sugarG;

    @DecimalMin(value = "0", message = "Saturated fat cannot be negative")
    @DecimalMax(value = "1000", message = "Saturated fat is too high")
    private Double saturatedFatG;

    @DecimalMin(value = "0", message = "Sodium cannot be negative")
    @DecimalMax(value = "1000000", message = "Sodium is too high")
    private Double sodiumMg;

    @DecimalMin(value = "0", message = "Magnesium cannot be negative")
    @DecimalMax(value = "1000000", message = "Magnesium is too high")
    private Double magnesiumMg;

    @DecimalMin(value = "0", message = "Potassium cannot be negative")
    @DecimalMax(value = "1000000", message = "Potassium is too high")
    private Double potassiumMg;

    @Size(max = 255)
    private String servingLabel;

    @DecimalMin(value = "0", message = "Serving amount cannot be negative")
    @DecimalMax(value = "100000", message = "Serving amount is too high")
    private Double servingAmount;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getBrand() { return brand; }
    public void setBrand(String brand) { this.brand = brand; }
    public String getBarcode() { return barcode; }
    public void setBarcode(String barcode) { this.barcode = barcode; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getReferenceUnit() { return referenceUnit; }
    public void setReferenceUnit(String referenceUnit) { this.referenceUnit = referenceUnit; }
    public NutritionBasis getNutritionBasis() { return nutritionBasis; }
    public void setNutritionBasis(NutritionBasis nutritionBasis) { this.nutritionBasis = nutritionBasis; }
    public Double getCalories() { return calories; }
    public void setCalories(Double calories) { this.calories = calories; }
    public Double getProteinG() { return proteinG; }
    public void setProteinG(Double proteinG) { this.proteinG = proteinG; }
    public Double getCarbohydratesG() { return carbohydratesG; }
    public void setCarbohydratesG(Double carbohydratesG) { this.carbohydratesG = carbohydratesG; }
    public Double getFatG() { return fatG; }
    public void setFatG(Double fatG) { this.fatG = fatG; }
    public Double getFiberG() { return fiberG; }
    public void setFiberG(Double fiberG) { this.fiberG = fiberG; }
    public Double getSugarG() { return sugarG; }
    public void setSugarG(Double sugarG) { this.sugarG = sugarG; }
    public Double getSaturatedFatG() { return saturatedFatG; }
    public void setSaturatedFatG(Double saturatedFatG) { this.saturatedFatG = saturatedFatG; }
    public Double getSodiumMg() { return sodiumMg; }
    public void setSodiumMg(Double sodiumMg) { this.sodiumMg = sodiumMg; }
    public Double getMagnesiumMg() { return magnesiumMg; }
    public void setMagnesiumMg(Double magnesiumMg) { this.magnesiumMg = magnesiumMg; }
    public Double getPotassiumMg() { return potassiumMg; }
    public void setPotassiumMg(Double potassiumMg) { this.potassiumMg = potassiumMg; }
    public String getServingLabel() { return servingLabel; }
    public void setServingLabel(String servingLabel) { this.servingLabel = servingLabel; }
    public Double getServingAmount() { return servingAmount; }
    public void setServingAmount(Double servingAmount) { this.servingAmount = servingAmount; }
}
