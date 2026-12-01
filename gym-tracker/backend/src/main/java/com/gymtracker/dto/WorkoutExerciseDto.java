package com.gymtracker.dto;

import com.gymtracker.model.Equipment;
import com.gymtracker.model.MuscleGroup;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.ArrayList;
import java.util.List;

public class WorkoutExerciseDto {
    private Long id;

    @NotNull(message = "Exercise ID is required")
    private Long exerciseId;

    private String exerciseName;
    private MuscleGroup muscleGroup;
    private Equipment equipment;
    private Integer orderIndex = 0;
    private String notes;

    @Valid
    private List<ExerciseSetDto> sets = new ArrayList<>();

    public WorkoutExerciseDto() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getExerciseId() { return exerciseId; }
    public void setExerciseId(Long exerciseId) { this.exerciseId = exerciseId; }
    public String getExerciseName() { return exerciseName; }
    public void setExerciseName(String exerciseName) { this.exerciseName = exerciseName; }
    public MuscleGroup getMuscleGroup() { return muscleGroup; }
    public void setMuscleGroup(MuscleGroup muscleGroup) { this.muscleGroup = muscleGroup; }
    public Equipment getEquipment() { return equipment; }
    public void setEquipment(Equipment equipment) { this.equipment = equipment; }
    public Integer getOrderIndex() { return orderIndex; }
    public void setOrderIndex(Integer orderIndex) { this.orderIndex = orderIndex; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public List<ExerciseSetDto> getSets() { return sets; }
    public void setSets(List<ExerciseSetDto> sets) { this.sets = sets; }
}
