package com.gymtracker.progress;

import com.gymtracker.model.User;
import com.gymtracker.profile.HealthProfileRepository;
import com.gymtracker.repository.UserRepository;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class ProgressService {

    private final ProgressRecordRepository repository;
    private final UserRepository userRepository;
    private final HealthProfileRepository healthProfileRepository;

    public ProgressService(ProgressRecordRepository repository,
                           UserRepository userRepository,
                           HealthProfileRepository healthProfileRepository) {
        this.repository = repository;
        this.userRepository = userRepository;
        this.healthProfileRepository = healthProfileRepository;
    }

    @Transactional(readOnly = true)
    public List<ProgressRecordDto> getProgress(User user) {
        return repository.findByUserIdOrderByRecordDateDescCreatedAtDesc(user.getId())
                .stream()
                .map(this::toDto)
                .toList();
    }

    @Transactional
    public ProgressRecordDto addProgress(User user, ProgressRecordDto dto) {
        ProgressRecord record = new ProgressRecord();
        record.setUser(user);
        record.setRecordDate(dto.getRecordDate() != null ? dto.getRecordDate() : LocalDate.now());
        record.setWeightKg(dto.getWeightKg());
        record.setBodyFatPct(dto.getBodyFatPct());
        record.setWaistCm(dto.getWaistCm());
        record.setChestCm(dto.getChestCm());
        record.setArmCm(dto.getArmCm());
        record.setNotes(dto.getNotes());

        ProgressRecord saved = repository.save(record);

        // Keep current weight synchronized on User & HealthProfile
        user.setWeightKg(dto.getWeightKg());
        userRepository.save(user);
        healthProfileRepository.findByUserId(user.getId()).ifPresent(hp -> {
            hp.setWeightKg(dto.getWeightKg());
            healthProfileRepository.save(hp);
        });

        return toDto(saved);
    }

    @Transactional
    public void deleteProgress(User user, Long id) {
        ProgressRecord record = repository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Progress record not found: " + id));
        if (!record.getUser().getId().equals(user.getId())) {
            throw new SecurityException("Unauthorized access to progress record");
        }
        repository.delete(record);
    }

    private ProgressRecordDto toDto(ProgressRecord r) {
        ProgressRecordDto dto = new ProgressRecordDto();
        dto.setId(r.getId());
        dto.setRecordDate(r.getRecordDate());
        dto.setWeightKg(r.getWeightKg());
        dto.setBodyFatPct(r.getBodyFatPct());
        dto.setWaistCm(r.getWaistCm());
        dto.setChestCm(r.getChestCm());
        dto.setArmCm(r.getArmCm());
        dto.setNotes(r.getNotes());
        dto.setCreatedAt(r.getCreatedAt());
        return dto;
    }

    public static class ProgressRecordDto {
        private Long id;
        private LocalDate recordDate;
        @NotNull(message = "Weight is required")
        @Positive(message = "Weight must be positive")
        private Double weightKg;
        private Double bodyFatPct;
        private Double waistCm;
        private Double chestCm;
        private Double armCm;
        private String notes;
        private LocalDateTime createdAt;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public LocalDate getRecordDate() { return recordDate; }
        public void setRecordDate(LocalDate recordDate) { this.recordDate = recordDate; }
        public Double getWeightKg() { return weightKg; }
        public void setWeightKg(Double weightKg) { this.weightKg = weightKg; }
        public Double getBodyFatPct() { return bodyFatPct; }
        public void setBodyFatPct(Double bodyFatPct) { this.bodyFatPct = bodyFatPct; }
        public Double getWaistCm() { return waistCm; }
        public void setWaistCm(Double waistCm) { this.waistCm = waistCm; }
        public Double getChestCm() { return chestCm; }
        public void setChestCm(Double chestCm) { this.chestCm = chestCm; }
        public Double getArmCm() { return armCm; }
        public void setArmCm(Double armCm) { this.armCm = armCm; }
        public String getNotes() { return notes; }
        public void setNotes(String notes) { this.notes = notes; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    }
}
