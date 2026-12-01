package com.gymtracker.dto;

import com.gymtracker.model.MuscleGroup;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class AnalyticsResponseDto {
    private String period;
    private LocalDate startDate;
    private LocalDate endDate;
    private MuscleGroup selectedMuscle;
    private List<GrowthDataPointDto> timeline = new ArrayList<>();
    private List<MuscleStatsDto> muscleStats = new ArrayList<>();
    private Integer totalWorkouts = 0;
    private Integer totalSets = 0;
    private Integer totalReps = 0;
    private Double totalVolumeKg = 0.0;
    private List<PersonalRecordDto> personalRecords = new ArrayList<>();

    public AnalyticsResponseDto() {}

    public String getPeriod() { return period; }
    public void setPeriod(String period) { this.period = period; }
    public LocalDate getStartDate() { return startDate; }
    public void setStartDate(LocalDate startDate) { this.startDate = startDate; }
    public LocalDate getEndDate() { return endDate; }
    public void setEndDate(LocalDate endDate) { this.endDate = endDate; }
    public MuscleGroup getSelectedMuscle() { return selectedMuscle; }
    public void setSelectedMuscle(MuscleGroup selectedMuscle) { this.selectedMuscle = selectedMuscle; }
    public List<GrowthDataPointDto> getTimeline() { return timeline; }
    public void setTimeline(List<GrowthDataPointDto> timeline) { this.timeline = timeline; }
    public List<MuscleStatsDto> getMuscleStats() { return muscleStats; }
    public void setMuscleStats(List<MuscleStatsDto> muscleStats) { this.muscleStats = muscleStats; }
    public Integer getTotalWorkouts() { return totalWorkouts; }
    public void setTotalWorkouts(Integer totalWorkouts) { this.totalWorkouts = totalWorkouts; }
    public Integer getTotalSets() { return totalSets; }
    public void setTotalSets(Integer totalSets) { this.totalSets = totalSets; }
    public Integer getTotalReps() { return totalReps; }
    public void setTotalReps(Integer totalReps) { this.totalReps = totalReps; }
    public Double getTotalVolumeKg() { return totalVolumeKg; }
    public void setTotalVolumeKg(Double totalVolumeKg) { this.totalVolumeKg = totalVolumeKg; }
    public List<PersonalRecordDto> getPersonalRecords() { return personalRecords; }
    public void setPersonalRecords(List<PersonalRecordDto> personalRecords) { this.personalRecords = personalRecords; }
}
