package com.gymtracker.lifestyle;

import com.gymtracker.model.User;
import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "lifestyle_records")
public class LifestyleRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false)
    private LocalDate recordedDate = LocalDate.now();

    private Integer age;
    private Double sleepDuration;
    private Integer qualityOfSleep;
    private Integer physicalActivityLevel;
    private Integer stressLevel;
    private Integer heartRate;
    private Integer dailySteps;
    private Integer clusterId;
    private String clusterLabel;
    private Double fitScore;
    private Double distance;

    @Column(columnDefinition = "TEXT")
    private String traitsJson;

    @Column(columnDefinition = "TEXT")
    private String strengthsJson;

    @Column(columnDefinition = "TEXT")
    private String risksJson;

    @Column(columnDefinition = "TEXT")
    private String adviceJson;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public LocalDate getRecordedDate() { return recordedDate; }
    public void setRecordedDate(LocalDate recordedDate) { this.recordedDate = recordedDate; }
    public Integer getAge() { return age; }
    public void setAge(Integer age) { this.age = age; }
    public Double getSleepDuration() { return sleepDuration; }
    public void setSleepDuration(Double sleepDuration) { this.sleepDuration = sleepDuration; }
    public Integer getQualityOfSleep() { return qualityOfSleep; }
    public void setQualityOfSleep(Integer qualityOfSleep) { this.qualityOfSleep = qualityOfSleep; }
    public Integer getPhysicalActivityLevel() { return physicalActivityLevel; }
    public void setPhysicalActivityLevel(Integer physicalActivityLevel) { this.physicalActivityLevel = physicalActivityLevel; }
    public Integer getStressLevel() { return stressLevel; }
    public void setStressLevel(Integer stressLevel) { this.stressLevel = stressLevel; }
    public Integer getHeartRate() { return heartRate; }
    public void setHeartRate(Integer heartRate) { this.heartRate = heartRate; }
    public Integer getDailySteps() { return dailySteps; }
    public void setDailySteps(Integer dailySteps) { this.dailySteps = dailySteps; }
    public Integer getClusterId() { return clusterId; }
    public void setClusterId(Integer clusterId) { this.clusterId = clusterId; }
    public String getClusterLabel() { return clusterLabel; }
    public void setClusterLabel(String clusterLabel) { this.clusterLabel = clusterLabel; }
    public Double getFitScore() { return fitScore; }
    public void setFitScore(Double fitScore) { this.fitScore = fitScore; }
    public Double getDistance() { return distance; }
    public void setDistance(Double distance) { this.distance = distance; }
    public String getTraitsJson() { return traitsJson; }
    public void setTraitsJson(String traitsJson) { this.traitsJson = traitsJson; }
    public String getStrengthsJson() { return strengthsJson; }
    public void setStrengthsJson(String strengthsJson) { this.strengthsJson = strengthsJson; }
    public String getRisksJson() { return risksJson; }
    public void setRisksJson(String risksJson) { this.risksJson = risksJson; }
    public String getAdviceJson() { return adviceJson; }
    public void setAdviceJson(String adviceJson) { this.adviceJson = adviceJson; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
