package com.gymtracker.dto;

import com.gymtracker.model.Equipment;
import com.gymtracker.model.MuscleGroup;

public class ExerciseDto {
    private Long id;
    private String externalId;
    private String name;
    private MuscleGroup muscleGroup;
    private MuscleGroup secondaryMuscle;
    private Equipment equipment;
    private String description;
    private String instructions;
    private String imageUrl;
    private String level;
    private String category;
    private Boolean isCustom;

    public ExerciseDto() {}

    public ExerciseDto(Long id, String name, MuscleGroup muscleGroup, MuscleGroup secondaryMuscle,
                       Equipment equipment, String description, String instructions, Boolean isCustom) {
        this.id = id;
        this.name = name;
        this.muscleGroup = muscleGroup;
        this.secondaryMuscle = secondaryMuscle;
        this.equipment = equipment;
        this.description = description;
        this.instructions = instructions;
        this.isCustom = isCustom;
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public MuscleGroup getMuscleGroup() { return muscleGroup; }
    public void setMuscleGroup(MuscleGroup muscleGroup) { this.muscleGroup = muscleGroup; }
    public MuscleGroup getSecondaryMuscle() { return secondaryMuscle; }
    public void setSecondaryMuscle(MuscleGroup secondaryMuscle) { this.secondaryMuscle = secondaryMuscle; }
    public Equipment getEquipment() { return equipment; }
    public void setEquipment(Equipment equipment) { this.equipment = equipment; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getInstructions() { return instructions; }
    public void setInstructions(String instructions) { this.instructions = instructions; }
    public Boolean getIsCustom() { return isCustom; }
    public void setIsCustom(Boolean isCustom) { this.isCustom = isCustom; }
    public String getExternalId() { return externalId; }
    public void setExternalId(String externalId) { this.externalId = externalId; }
    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
    public String getLevel() { return level; }
    public void setLevel(String level) { this.level = level; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
}
