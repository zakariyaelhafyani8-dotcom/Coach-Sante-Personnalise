package com.gymtracker.healthdashboard;

import com.gymtracker.model.User;
import com.gymtracker.progress.ProgressRecord;
import com.gymtracker.progress.ProgressRecordRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Function;

@Service
public class HealthBodyProgressService {

    private final ProgressRecordRepository progressRecordRepository;

    public HealthBodyProgressService(ProgressRecordRepository progressRecordRepository) {
        this.progressRecordRepository = progressRecordRepository;
    }

    @Transactional(readOnly = true)
    public HealthBodyProgressDto aggregate(User user, HealthPeriodResolver.HealthPeriod period) {
        List<ProgressRecord> records = progressRecordRepository.findByUserIdOrderByRecordDateDescCreatedAtDesc(user.getId()).stream()
                .filter(record -> !record.getRecordDate().isBefore(period.start()) && !record.getRecordDate().isAfter(period.end()))
                .sorted(Comparator.comparing(ProgressRecord::getRecordDate).thenComparing(ProgressRecord::getCreatedAt).thenComparing(ProgressRecord::getId, Comparator.nullsFirst(Comparator.naturalOrder())))
                .toList();

        HealthMeasurementDto weight = measurement("WEIGHT", "Weight", "kg", records, ProgressRecord::getWeightKg, BigDecimal::valueOf);
        HealthMeasurementDto bodyFat = measurement("BODY_FAT_PCT", "Body fat", "%", records, ProgressRecord::getBodyFatPct, BigDecimal::valueOf);
        HealthMeasurementDto waist = measurement("WAIST_CM", "Waist", "cm", records, ProgressRecord::getWaistCm, BigDecimal::valueOf);
        HealthMeasurementDto chest = measurement("CHEST_CM", "Chest", "cm", records, ProgressRecord::getChestCm, BigDecimal::valueOf);
        HealthMeasurementDto arm = measurement("ARM_CM", "Arm", "cm", records, ProgressRecord::getArmCm, BigDecimal::valueOf);
        List<HealthMeasurementDto> measurements = List.of(weight, bodyFat, waist, chest, arm);
        List<HealthMeasurementPointDto> history = weight.history();

        return new HealthBodyProgressDto(
                period.start(), period.end(),
                weight.lastValue(), weight.firstValue(), weight.lastValue(),
                weight.change(), weight.changePercentage(), weight.lastDate(), weight.records(), weight.dataAvailable(),
                measurements, history
        );
    }

    private <T> HealthMeasurementDto measurement(String metric, String label, String unit, List<ProgressRecord> records,
                                                 Function<ProgressRecord, T> extractor, Function<T, BigDecimal> converter) {
        List<HealthMeasurementPointDto> points = new ArrayList<>();
        for (ProgressRecord record : records) {
            T raw = extractor.apply(record);
            if (raw == null) continue;
            points.add(new HealthMeasurementPointDto(record.getRecordDate(), metric, converter.apply(raw), unit));
        }
        BigDecimal first = points.isEmpty() ? null : points.get(0).value();
        BigDecimal last = points.isEmpty() ? null : points.get(points.size() - 1).value();
        BigDecimal change = first == null || last == null ? null : scale(last.subtract(first));
        BigDecimal changePercentage = first == null || first.compareTo(BigDecimal.ZERO) == 0 ? null
                : change.divide(first, 6, RoundingMode.HALF_UP).multiply(BigDecimal.valueOf(100)).setScale(6, RoundingMode.HALF_UP);
        return new HealthMeasurementDto(metric, label, unit, first, last,
                points.isEmpty() ? null : points.get(0).date(), points.isEmpty() ? null : points.get(points.size() - 1).date(),
                change, changePercentage, points.size(), !points.isEmpty(), points);
    }

    private BigDecimal scale(BigDecimal value) { return value.setScale(6, RoundingMode.HALF_UP); }
}
