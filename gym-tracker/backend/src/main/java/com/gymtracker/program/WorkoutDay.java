package com.gymtracker.program;

import jakarta.persistence.*;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "workout_days",
        uniqueConstraints = @UniqueConstraint(name = "uq_program_day", columnNames = {"program_version_id", "day_index"}))
public class WorkoutDay {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "program_version_id", nullable = false)
    private ProgramVersion programVersion;

    @Column(nullable = false)
    private Integer dayIndex;

    @Column(nullable = false)
    private String name;

    @Column(length = 500)
    private String focusMuscles;

    private Integer estimatedDurationMinutes;

    @OneToMany(mappedBy = "workoutDay", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("orderIndex ASC")
    private List<ProgramDayExercise> exercises = new ArrayList<>();

    public void addExercise(ProgramDayExercise exercise) {
        exercises.add(exercise);
        exercise.setWorkoutDay(this);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public ProgramVersion getProgramVersion() { return programVersion; }
    public void setProgramVersion(ProgramVersion programVersion) { this.programVersion = programVersion; }
    public Integer getDayIndex() { return dayIndex; }
    public void setDayIndex(Integer dayIndex) { this.dayIndex = dayIndex; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getFocusMuscles() { return focusMuscles; }
    public void setFocusMuscles(String focusMuscles) { this.focusMuscles = focusMuscles; }
    public Integer getEstimatedDurationMinutes() { return estimatedDurationMinutes; }
    public void setEstimatedDurationMinutes(Integer estimatedDurationMinutes) { this.estimatedDurationMinutes = estimatedDurationMinutes; }
    public List<ProgramDayExercise> getExercises() { return exercises; }
    public void setExercises(List<ProgramDayExercise> exercises) { this.exercises = exercises; }
}
