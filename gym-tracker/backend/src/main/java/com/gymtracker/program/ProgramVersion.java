package com.gymtracker.program;

import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "program_versions",
        uniqueConstraints = @UniqueConstraint(name = "uq_program_version", columnNames = {"program_id", "version_number"}))
public class ProgramVersion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "program_id", nullable = false)
    private WorkoutProgram program;

    @Column(nullable = false)
    private Integer versionNumber;

    @Column(nullable = false, length = 30)
    private String origin = "AI_GENERATED";

    private String generatorVersion;
    private Long seed;
    private String progressionType;
    private Integer deloadWeek;
    private Double weeklyLoadIncrementPct;
    private Integer weeklySetIncrement;

    @Column(length = 1000)
    private String reassessment;

    @Column(length = 4000)
    private String weeklyVolumeJson;

    @Column(length = 4000)
    private String assumptionsJson;

    @Column(length = 1000)
    private String notes;

    @OneToMany(mappedBy = "programVersion", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("dayIndex ASC")
    private List<WorkoutDay> days = new ArrayList<>();

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public void addDay(WorkoutDay day) {
        days.add(day);
        day.setProgramVersion(this);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public WorkoutProgram getProgram() { return program; }
    public void setProgram(WorkoutProgram program) { this.program = program; }
    public Integer getVersionNumber() { return versionNumber; }
    public void setVersionNumber(Integer versionNumber) { this.versionNumber = versionNumber; }
    public String getOrigin() { return origin; }
    public void setOrigin(String origin) { this.origin = origin; }
    public String getGeneratorVersion() { return generatorVersion; }
    public void setGeneratorVersion(String generatorVersion) { this.generatorVersion = generatorVersion; }
    public Long getSeed() { return seed; }
    public void setSeed(Long seed) { this.seed = seed; }
    public String getProgressionType() { return progressionType; }
    public void setProgressionType(String progressionType) { this.progressionType = progressionType; }
    public Integer getDeloadWeek() { return deloadWeek; }
    public void setDeloadWeek(Integer deloadWeek) { this.deloadWeek = deloadWeek; }
    public Double getWeeklyLoadIncrementPct() { return weeklyLoadIncrementPct; }
    public void setWeeklyLoadIncrementPct(Double weeklyLoadIncrementPct) { this.weeklyLoadIncrementPct = weeklyLoadIncrementPct; }
    public Integer getWeeklySetIncrement() { return weeklySetIncrement; }
    public void setWeeklySetIncrement(Integer weeklySetIncrement) { this.weeklySetIncrement = weeklySetIncrement; }
    public String getReassessment() { return reassessment; }
    public void setReassessment(String reassessment) { this.reassessment = reassessment; }
    public String getWeeklyVolumeJson() { return weeklyVolumeJson; }
    public void setWeeklyVolumeJson(String weeklyVolumeJson) { this.weeklyVolumeJson = weeklyVolumeJson; }
    public String getAssumptionsJson() { return assumptionsJson; }
    public void setAssumptionsJson(String assumptionsJson) { this.assumptionsJson = assumptionsJson; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public List<WorkoutDay> getDays() { return days; }
    public void setDays(List<WorkoutDay> days) { this.days = days; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
