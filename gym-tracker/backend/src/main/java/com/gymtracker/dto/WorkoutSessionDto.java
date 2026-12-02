package com.gymtracker.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class WorkoutSessionDto {
    private Long id;

    @NotNull(message = "Session date is required")
    private LocalDate sessionDate;

    @NotBlank(message = "Session title is required")
    private String title;

    private String notes;
    private Integer durationMinutes;
    private Long programVersionId;
    private Long programDayId;
    private Integer weekIndex;

    @Valid
    private List<WorkoutExerciseDto> exercises = new ArrayList<>();

    // Calculated summary stats
    private Integer totalSets = 0;
    private Integer totalReps = 0;
    private Double totalVolumeKg = 0.0;

    public WorkoutSessionDto() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public LocalDate getSessionDate() { return sessionDate; }
    public void setSessionDate(LocalDate sessionDate) { this.sessionDate = sessionDate; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public Integer getDurationMinutes() { return durationMinutes; }
    public void setDurationMinutes(Integer durationMinutes) { this.durationMinutes = durationMinutes; }
    public Long getProgramVersionId() { return programVersionId; }
    public void setProgramVersionId(Long programVersionId) { this.programVersionId = programVersionId; }
    public Long getProgramDayId() { return programDayId; }
    public void setProgramDayId(Long programDayId) { this.programDayId = programDayId; }
    public Integer getWeekIndex() { return weekIndex; }
    public void setWeekIndex(Integer weekIndex) { this.weekIndex = weekIndex; }
    public List<WorkoutExerciseDto> getExercises() { return exercises; }
    public void setExercises(List<WorkoutExerciseDto> exercises) { this.exercises = exercises; }
    public Integer getTotalSets() { return totalSets; }
    public void setTotalSets(Integer totalSets) { this.totalSets = totalSets; }
    public Integer getTotalReps() { return totalReps; }
    public void setTotalReps(Integer totalReps) { this.totalReps = totalReps; }
    public Double getTotalVolumeKg() { return totalVolumeKg; }
    public void setTotalVolumeKg(Double totalVolumeKg) { this.totalVolumeKg = totalVolumeKg; }
}
