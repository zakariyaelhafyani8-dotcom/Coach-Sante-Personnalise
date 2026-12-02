package com.gymtracker.profile;

import com.gymtracker.model.User;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "user_goals")
public class UserGoal {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false, length = 50)
    private String goalType; // WEIGHT_LOSS, MUSCLE_GAIN, MAINTENANCE, STRENGTH, ENDURANCE

    private Double targetWeightKg;
    private Integer dailyCalorieTarget;
    @Column(name = "daily_protein_g")
    private Integer dailyProteinG;
    private Integer weeklyWorkoutTarget;

    @Column(nullable = false)
    private Boolean active = true;

    @Column(name = "daily_carbohydrate_g", precision = 18, scale = 6)
    private BigDecimal dailyCarbohydrateG;
    @Column(name = "daily_fat_g", precision = 18, scale = 6)
    private BigDecimal dailyFatG;
    @Column(name = "daily_fiber_g", precision = 18, scale = 6)
    private BigDecimal dailyFiberG;
    @Column(name = "effective_from", nullable = false)
    private LocalDate effectiveFrom = LocalDate.now();

    @Column(length = 500)
    private String notes;

    @Version
    private Long version = 0L;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    private LocalDateTime updatedAt = LocalDateTime.now();

    @PreUpdate
    public void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public String getGoalType() { return goalType; }
    public void setGoalType(String goalType) { this.goalType = goalType; }
    public Double getTargetWeightKg() { return targetWeightKg; }
    public void setTargetWeightKg(Double targetWeightKg) { this.targetWeightKg = targetWeightKg; }
    public Integer getDailyCalorieTarget() { return dailyCalorieTarget; }
    public void setDailyCalorieTarget(Integer dailyCalorieTarget) { this.dailyCalorieTarget = dailyCalorieTarget; }
    public Integer getDailyProteinG() { return dailyProteinG; }
    public void setDailyProteinG(Integer dailyProteinG) { this.dailyProteinG = dailyProteinG; }
    public Integer getWeeklyWorkoutTarget() { return weeklyWorkoutTarget; }
    public void setWeeklyWorkoutTarget(Integer weeklyWorkoutTarget) { this.weeklyWorkoutTarget = weeklyWorkoutTarget; }
    public Boolean getActive() { return active; }
    public void setActive(Boolean active) { this.active = active; }
    public BigDecimal getDailyCarbohydrateG() { return dailyCarbohydrateG; }
    public void setDailyCarbohydrateG(BigDecimal dailyCarbohydrateG) { this.dailyCarbohydrateG = dailyCarbohydrateG; }
    public BigDecimal getDailyFatG() { return dailyFatG; }
    public void setDailyFatG(BigDecimal dailyFatG) { this.dailyFatG = dailyFatG; }
    public BigDecimal getDailyFiberG() { return dailyFiberG; }
    public void setDailyFiberG(BigDecimal dailyFiberG) { this.dailyFiberG = dailyFiberG; }
    public LocalDate getEffectiveFrom() { return effectiveFrom; }
    public void setEffectiveFrom(LocalDate effectiveFrom) { this.effectiveFrom = effectiveFrom; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public Long getVersion() { return version; }
    public void setVersion(Long version) { this.version = version; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
