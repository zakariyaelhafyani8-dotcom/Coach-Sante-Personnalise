package com.gymtracker.nutrition;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "food_items")
public class FoodItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String slug;

    @Column(nullable = false)
    private String name;

    private String category;
    private String servingLabel;
    @Column(name = "serving_g")
    private Double servingG;
    private Double kcal;
    @Column(name = "protein_g")
    private Double proteinG;
    @Column(name = "fiber_g")
    private Double fiberG;
    @Column(name = "carbs_g")
    private Double carbsG;
    @Column(name = "fat_g")
    private Double fatG;
    @Column(name = "sugar_g")
    private Double sugarG;
    @Column(name = "sat_fat_g")
    private Double satFatG;
    @Column(name = "sodium_mg")
    private Double sodiumMg;
    @Column(name = "magnesium_mg")
    private Double magnesiumMg;
    @Column(name = "potassium_mg")
    private Double potassiumMg;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getSlug() { return slug; }
    public void setSlug(String slug) { this.slug = slug; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getServingLabel() { return servingLabel; }
    public void setServingLabel(String servingLabel) { this.servingLabel = servingLabel; }
    public Double getServingG() { return servingG; }
    public void setServingG(Double servingG) { this.servingG = servingG; }
    public Double getKcal() { return kcal; }
    public void setKcal(Double kcal) { this.kcal = kcal; }
    public Double getProteinG() { return proteinG; }
    public void setProteinG(Double proteinG) { this.proteinG = proteinG; }
    public Double getFiberG() { return fiberG; }
    public void setFiberG(Double fiberG) { this.fiberG = fiberG; }
    public Double getCarbsG() { return carbsG; }
    public void setCarbsG(Double carbsG) { this.carbsG = carbsG; }
    public Double getFatG() { return fatG; }
    public void setFatG(Double fatG) { this.fatG = fatG; }
    public Double getSugarG() { return sugarG; }
    public void setSugarG(Double sugarG) { this.sugarG = sugarG; }
    public Double getSatFatG() { return satFatG; }
    public void setSatFatG(Double satFatG) { this.satFatG = satFatG; }
    public Double getSodiumMg() { return sodiumMg; }
    public void setSodiumMg(Double sodiumMg) { this.sodiumMg = sodiumMg; }
    public Double getMagnesiumMg() { return magnesiumMg; }
    public void setMagnesiumMg(Double magnesiumMg) { this.magnesiumMg = magnesiumMg; }
    public Double getPotassiumMg() { return potassiumMg; }
    public void setPotassiumMg(Double potassiumMg) { this.potassiumMg = potassiumMg; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
