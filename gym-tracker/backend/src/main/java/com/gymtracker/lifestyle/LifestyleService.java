package com.gymtracker.lifestyle;

import com.gymtracker.model.User;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class LifestyleService {

    private final LifestyleRecordRepository lifestyleRecordRepository;
    private final SleepRecordRepository sleepRecordRepository;
    private final DailyActivityRepository dailyActivityRepository;

    public LifestyleService(LifestyleRecordRepository lifestyleRecordRepository,
                            SleepRecordRepository sleepRecordRepository,
                            DailyActivityRepository dailyActivityRepository) {
        this.lifestyleRecordRepository = lifestyleRecordRepository;
        this.sleepRecordRepository = sleepRecordRepository;
        this.dailyActivityRepository = dailyActivityRepository;
    }

    @Transactional(readOnly = true)
    public List<LifestyleRecordDto> getLifestyleRecords(User user) {
        return lifestyleRecordRepository.findByUserIdOrderByRecordedDateDescCreatedAtDesc(user.getId())
                .stream()
                .map(r -> new LifestyleRecordDto(
                        r.getId(), r.getRecordedDate(), r.getAge(), r.getSleepDuration(),
                        r.getQualityOfSleep(), r.getPhysicalActivityLevel(), r.getStressLevel(),
                        r.getHeartRate(), r.getDailySteps(), r.getClusterId(), r.getClusterLabel(),
                        r.getFitScore(), r.getDistance(), r.getTraitsJson(), r.getStrengthsJson(),
                        r.getRisksJson(), r.getAdviceJson(), r.getCreatedAt()
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<SleepRecordDto> getSleepRecords(User user) {
        return sleepRecordRepository.findByUserIdOrderByRecordDateDescCreatedAtDesc(user.getId())
                .stream()
                .map(s -> new SleepRecordDto(s.getId(), s.getRecordDate(), s.getDurationHours(),
                        s.getQualityScore(), s.getSleepDisorder(), s.getNotes(), s.getCreatedAt()))
                .toList();
    }

    @Transactional
    public SleepRecordDto addSleepRecord(User user, SleepRecordDto dto) {
        SleepRecord sr = new SleepRecord();
        sr.setUser(user);
        sr.setRecordDate(dto.getRecordDate() != null ? dto.getRecordDate() : LocalDate.now());
        sr.setDurationHours(dto.getDurationHours());
        sr.setQualityScore(dto.getQualityScore());
        sr.setSleepDisorder(dto.getSleepDisorder());
        sr.setNotes(dto.getNotes());
        SleepRecord saved = sleepRecordRepository.save(sr);
        return new SleepRecordDto(saved.getId(), saved.getRecordDate(), saved.getDurationHours(),
                saved.getQualityScore(), saved.getSleepDisorder(), saved.getNotes(), saved.getCreatedAt());
    }

    @Transactional(readOnly = true)
    public List<DailyActivityDto> getDailyActivities(User user) {
        return dailyActivityRepository.findByUserIdOrderByActivityDateDescCreatedAtDesc(user.getId())
                .stream()
                .map(a -> new DailyActivityDto(a.getId(), a.getActivityDate(), a.getSteps(),
                        a.getActiveMinutes(), a.getCaloriesBurned(), a.getRestingHeartRate(),
                        a.getStressLevel(), a.getCreatedAt()))
                .toList();
    }

    @Transactional
    public DailyActivityDto addDailyActivity(User user, DailyActivityDto dto) {
        DailyActivity da = new DailyActivity();
        da.setUser(user);
        da.setActivityDate(dto.getActivityDate() != null ? dto.getActivityDate() : LocalDate.now());
        da.setSteps(dto.getSteps());
        da.setActiveMinutes(dto.getActiveMinutes());
        da.setCaloriesBurned(dto.getCaloriesBurned());
        da.setRestingHeartRate(dto.getRestingHeartRate());
        da.setStressLevel(dto.getStressLevel());
        DailyActivity saved = dailyActivityRepository.save(da);
        return new DailyActivityDto(saved.getId(), saved.getActivityDate(), saved.getSteps(),
                saved.getActiveMinutes(), saved.getCaloriesBurned(), saved.getRestingHeartRate(),
                saved.getStressLevel(), saved.getCreatedAt());
    }

    public record LifestyleRecordDto(
            Long id, LocalDate recordedDate, Integer age, Double sleepDuration, Integer qualityOfSleep,
            Integer physicalActivityLevel, Integer stressLevel, Integer heartRate, Integer dailySteps,
            Integer clusterId, String clusterLabel, Double fitScore, Double distance,
            String traitsJson, String strengthsJson, String risksJson, String adviceJson, LocalDateTime createdAt
    ) {}

    public static class SleepRecordDto {
        private Long id;
        private LocalDate recordDate;
        @NotNull(message = "Duration hours is required")
        @Min(0) @Max(24)
        private Double durationHours;
        @NotNull(message = "Quality score is required")
        @Min(0) @Max(10)
        private Integer qualityScore;
        private String sleepDisorder;
        private String notes;
        private LocalDateTime createdAt;

        public SleepRecordDto() {}
        public SleepRecordDto(Long id, LocalDate recordDate, Double durationHours, Integer qualityScore,
                              String sleepDisorder, String notes, LocalDateTime createdAt) {
            this.id = id; this.recordDate = recordDate; this.durationHours = durationHours;
            this.qualityScore = qualityScore; this.sleepDisorder = sleepDisorder;
            this.notes = notes; this.createdAt = createdAt;
        }
        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public LocalDate getRecordDate() { return recordDate; }
        public void setRecordDate(LocalDate recordDate) { this.recordDate = recordDate; }
        public Double getDurationHours() { return durationHours; }
        public void setDurationHours(Double durationHours) { this.durationHours = durationHours; }
        public Integer getQualityScore() { return qualityScore; }
        public void setQualityScore(Integer qualityScore) { this.qualityScore = qualityScore; }
        public String getSleepDisorder() { return sleepDisorder; }
        public void setSleepDisorder(String sleepDisorder) { this.sleepDisorder = sleepDisorder; }
        public String getNotes() { return notes; }
        public void setNotes(String notes) { this.notes = notes; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    }

    public static class DailyActivityDto {
        private Long id;
        private LocalDate activityDate;
        private Integer steps;
        private Integer activeMinutes;
        private Integer caloriesBurned;
        private Integer restingHeartRate;
        private Integer stressLevel;
        private LocalDateTime createdAt;

        public DailyActivityDto() {}
        public DailyActivityDto(Long id, LocalDate activityDate, Integer steps, Integer activeMinutes,
                                Integer caloriesBurned, Integer restingHeartRate, Integer stressLevel, LocalDateTime createdAt) {
            this.id = id; this.activityDate = activityDate; this.steps = steps; this.activeMinutes = activeMinutes;
            this.caloriesBurned = caloriesBurned; this.restingHeartRate = restingHeartRate;
            this.stressLevel = stressLevel; this.createdAt = createdAt;
        }
        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public LocalDate getActivityDate() { return activityDate; }
        public void setActivityDate(LocalDate activityDate) { this.activityDate = activityDate; }
        public Integer getSteps() { return steps; }
        public void setSteps(Integer steps) { this.steps = steps; }
        public Integer getActiveMinutes() { return activeMinutes; }
        public void setActiveMinutes(Integer activeMinutes) { this.activeMinutes = activeMinutes; }
        public Integer getCaloriesBurned() { return caloriesBurned; }
        public void setCaloriesBurned(Integer caloriesBurned) { this.caloriesBurned = caloriesBurned; }
        public Integer getRestingHeartRate() { return restingHeartRate; }
        public void setRestingHeartRate(Integer restingHeartRate) { this.restingHeartRate = restingHeartRate; }
        public Integer getStressLevel() { return stressLevel; }
        public void setStressLevel(Integer stressLevel) { this.stressLevel = stressLevel; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    }
}
