package com.gymtracker.program;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "program_adaptation_history")
public class ProgramAdaptationHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "program_id", nullable = false)
    private WorkoutProgram program;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "from_version_id")
    private ProgramVersion fromVersion;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "to_version_id")
    private ProgramVersion toVersion;

    @Column(nullable = false, length = 30)
    private String origin = "AI_ADAPTATION";

    @Column(length = 1000)
    private String reason;

    @Column(length = 4000)
    private String changesJson;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public WorkoutProgram getProgram() { return program; }
    public void setProgram(WorkoutProgram program) { this.program = program; }
    public ProgramVersion getFromVersion() { return fromVersion; }
    public void setFromVersion(ProgramVersion fromVersion) { this.fromVersion = fromVersion; }
    public ProgramVersion getToVersion() { return toVersion; }
    public void setToVersion(ProgramVersion toVersion) { this.toVersion = toVersion; }
    public String getOrigin() { return origin; }
    public void setOrigin(String origin) { this.origin = origin; }
    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
    public String getChangesJson() { return changesJson; }
    public void setChangesJson(String changesJson) { this.changesJson = changesJson; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
