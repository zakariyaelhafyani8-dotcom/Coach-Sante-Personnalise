package com.gymtracker.nutrition;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "food_items")
public class FoodItem {

    @jakarta.persistence.Version
    private Long version = 0L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String slug;

    @Column(nullable = false)
    private String name;

    private String category;

    @Column(length = 2000)
    private String description;

    @Column(length = 255)
    private String brand;

    @Column(length = 64)
    private String barcode;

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

    @Column(name = "reference_unit", nullable = false, length = 30)
    private String referenceUnit = "g";

    @Enumerated(EnumType.STRING)
    @Column(name = "nutrition_basis", nullable = false, length = 30)
    private NutritionBasis nutritionBasis = NutritionBasis.UNKNOWN;

    @Enumerated(EnumType.STRING)
    @Column(name = "source_type", nullable = false, length = 30)
    private FoodSourceType sourceType = FoodSourceType.INTERNAL;

    @Column(name = "external_provider", length = 80)
    private String externalProvider;

    @Column(name = "external_id", length = 255)
    private String externalId;

    @Column(name = "external_source_url", length = 1000)
    private String externalSourceUrl;

    @Column(name = "owner_user_id")
    private Long ownerUserId;

    @Column(name = "imported_at")
    private LocalDateTime importedAt;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt = LocalDateTime.now();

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
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getBrand() { return brand; }
    public void setBrand(String brand) { this.brand = brand; }
    public String getBarcode() { return barcode; }
    public void setBarcode(String barcode) { this.barcode = barcode; }
    public String getReferenceUnit() { return referenceUnit; }
    public void setReferenceUnit(String referenceUnit) { this.referenceUnit = referenceUnit; }
    public NutritionBasis getNutritionBasis() { return nutritionBasis; }
    public void setNutritionBasis(NutritionBasis nutritionBasis) { this.nutritionBasis = nutritionBasis; }
    public FoodSourceType getSourceType() { return sourceType; }
    public void setSourceType(FoodSourceType sourceType) { this.sourceType = sourceType; }
    public String getExternalProvider() { return externalProvider; }
    public void setExternalProvider(String externalProvider) { this.externalProvider = externalProvider; }
    public String getExternalId() { return externalId; }
    public void setExternalId(String externalId) { this.externalId = externalId; }
    public String getExternalSourceUrl() { return externalSourceUrl; }
    public void setExternalSourceUrl(String externalSourceUrl) { this.externalSourceUrl = externalSourceUrl; }
    public Long getOwnerUserId() { return ownerUserId; }
    public void setOwnerUserId(Long ownerUserId) { this.ownerUserId = ownerUserId; }
    public LocalDateTime getImportedAt() { return importedAt; }
    public void setImportedAt(LocalDateTime importedAt) { this.importedAt = importedAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
    public Long getVersion() { return version; }
    public void setVersion(Long version) { this.version = version; }

    @PrePersist
    public void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
        updatedAt = createdAt;
    }

    @PreUpdate
    public void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
