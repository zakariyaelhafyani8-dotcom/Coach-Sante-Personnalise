package com.gymtracker.model;

import jakarta.persistence.*;

@Entity
@Table(name = "exercise_sets")
public class ExerciseSet {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "workout_exercise_id", nullable = false)
    private WorkoutExercise workoutExercise;

    @Column(nullable = false)
    private Integer setNumber;

    @Column(nullable = false)
    private Double weightKg;

    @Column(nullable = false)
    private Integer reps;

    private Double rpe; // Rate of Perceived Exertion (1 to 10)

    private Boolean isWarmup = false;

    public ExerciseSet() {
    }

    public ExerciseSet(Integer setNumber, Double weightKg, Integer reps) {
        this.setNumber = setNumber;
        this.weightKg = weightKg;
        this.reps = reps;
        this.isWarmup = false;
    }

    public ExerciseSet(Integer setNumber, Double weightKg, Integer reps, Double rpe, Boolean isWarmup) {
        this.setNumber = setNumber;
        this.weightKg = weightKg;
        this.reps = reps;
        this.rpe = rpe;
        this.isWarmup = isWarmup != null ? isWarmup : false;
    }

    // Getters and Setters
    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public WorkoutExercise getWorkoutExercise() {
        return workoutExercise;
    }

    public void setWorkoutExercise(WorkoutExercise workoutExercise) {
        this.workoutExercise = workoutExercise;
    }

    public Integer getSetNumber() {
        return setNumber;
    }

    public void setSetNumber(Integer setNumber) {
        this.setNumber = setNumber;
    }

    public Double getWeightKg() {
        return weightKg;
    }

    public void setWeightKg(Double weightKg) {
        this.weightKg = weightKg;
    }

    public Integer getReps() {
        return reps;
    }

    public void setReps(Integer reps) {
        this.reps = reps;
    }

    public Double getRpe() {
        return rpe;
    }

    public void setRpe(Double rpe) {
        this.rpe = rpe;
    }

    public Boolean getIsWarmup() {
        return isWarmup;
    }

    public void setIsWarmup(Boolean warmup) {
        isWarmup = warmup;
    }
}
