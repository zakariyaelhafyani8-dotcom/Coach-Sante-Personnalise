package com.gymtracker.program;

import com.gymtracker.model.Exercise;
import jakarta.persistence.*;

@Entity
@Table(name = "program_day_exercises")
public class ProgramDayExercise {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "workout_day_id", nullable = false)
    private WorkoutDay workoutDay;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "exercise_id")
    private Exercise exercise;

    private String externalExerciseId;

    @Column(nullable = false)
    private String exerciseName;

    @Column(length = 2000)
    private String description;

    @Column(length = 1000)
    private String imageUrl;

    @Column(length = 500)
    private String primaryMuscles;

    @Column(length = 500)
    private String secondaryMuscles;

    private String equipment;
    private String level;

    @Column(nullable = false)
    private Boolean isCompound = false;

    @Column(nullable = false)
    private Integer orderIndex = 0;

    @Column(nullable = false)
    private Integer sets = 3;

    @Column(nullable = false)
    private Integer repsMin = 8;

    @Column(nullable = false)
    private Integer repsMax = 12;

    private Integer rir;

    @Column(nullable = false)
    private Integer restSeconds = 90;

    private String tempo;

    @Column(length = 500)
    private String progressionNote;

    @Column(length = 500)
    private String matched;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public WorkoutDay getWorkoutDay() { return workoutDay; }
    public void setWorkoutDay(WorkoutDay workoutDay) { this.workoutDay = workoutDay; }
    public Exercise getExercise() { return exercise; }
    public void setExercise(Exercise exercise) { this.exercise = exercise; }
    public String getExternalExerciseId() { return externalExerciseId; }
    public void setExternalExerciseId(String externalExerciseId) { this.externalExerciseId = externalExerciseId; }
    public String getExerciseName() { return exerciseName; }
    public void setExerciseName(String exerciseName) { this.exerciseName = exerciseName; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
    public String getPrimaryMuscles() { return primaryMuscles; }
    public void setPrimaryMuscles(String primaryMuscles) { this.primaryMuscles = primaryMuscles; }
    public String getSecondaryMuscles() { return secondaryMuscles; }
    public void setSecondaryMuscles(String secondaryMuscles) { this.secondaryMuscles = secondaryMuscles; }
    public String getEquipment() { return equipment; }
    public void setEquipment(String equipment) { this.equipment = equipment; }
    public String getLevel() { return level; }
    public void setLevel(String level) { this.level = level; }
    public Boolean getIsCompound() { return isCompound; }
    public void setIsCompound(Boolean isCompound) { this.isCompound = isCompound; }
    public Integer getOrderIndex() { return orderIndex; }
    public void setOrderIndex(Integer orderIndex) { this.orderIndex = orderIndex; }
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
