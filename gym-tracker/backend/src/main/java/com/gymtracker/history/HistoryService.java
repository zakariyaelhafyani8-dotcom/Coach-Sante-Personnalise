package com.gymtracker.history;

import com.gymtracker.lifestyle.LifestyleRecord;
import com.gymtracker.lifestyle.LifestyleRecordRepository;
import com.gymtracker.model.User;
import com.gymtracker.model.WorkoutSession;
import com.gymtracker.progress.ProgressRecord;
import com.gymtracker.progress.ProgressRecordRepository;
import com.gymtracker.repository.WorkoutSessionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
public class HistoryService {

    private final RecommendationHistoryRepository recRepository;
    private final WorkoutSessionRepository workoutRepository;
    private final LifestyleRecordRepository lifestyleRepository;
    private final ProgressRecordRepository progressRepository;

    public HistoryService(RecommendationHistoryRepository recRepository,
                          WorkoutSessionRepository workoutRepository,
                          LifestyleRecordRepository lifestyleRepository,
                          ProgressRecordRepository progressRepository) {
        this.recRepository = recRepository;
        this.workoutRepository = workoutRepository;
        this.lifestyleRepository = lifestyleRepository;
        this.progressRepository = progressRepository;
    }

    @Transactional
    public RecommendationHistory saveRecommendation(User user, String serviceType, String requestJson, String responseJson, String summary) {
        RecommendationHistory item = new RecommendationHistory();
        item.setUser(user);
        item.setServiceType(serviceType);
        item.setRequestPayload(requestJson);
        item.setResponsePayload(responseJson);
        item.setSummary(summary);
        return recRepository.save(item);
    }

    @Transactional(readOnly = true)
    public HistoryResponseDto getUnifiedHistory(User user) {
        List<TimelineEventDto> events = new ArrayList<>();

        for (WorkoutSession ws : workoutRepository.findByUserIdOrderBySessionDateDesc(user.getId())) {
            LocalDateTime ts = ws.getSessionDate().atStartOfDay();
            events.add(new TimelineEventDto("WORKOUT", ws.getId(), ws.getTitle(),
                    ws.getDurationMinutes() != null ? ws.getDurationMinutes() + " min" : "Séance enregistrée", ts));
        }

        for (RecommendationHistory rec : recRepository.findByUserIdOrderByCreatedAtDesc(user.getId())) {
            events.add(new TimelineEventDto("AI_" + rec.getServiceType(), rec.getId(),
                    rec.getServiceType(), rec.getSummary(), rec.getCreatedAt()));
        }

        for (LifestyleRecord lr : lifestyleRepository.findByUserIdOrderByRecordedDateDescCreatedAtDesc(user.getId())) {
            events.add(new TimelineEventDto("LIFESTYLE", lr.getId(),
                    lr.getClusterLabel() != null ? lr.getClusterLabel() : "Analyse mode de vie",
                    lr.getFitScore() != null ? "Fit score: " + lr.getFitScore() : "Enregistrement lifestyle",
                    lr.getCreatedAt()));
        }

        for (ProgressRecord pr : progressRepository.findByUserIdOrderByRecordDateDescCreatedAtDesc(user.getId())) {
            events.add(new TimelineEventDto("PROGRESS", pr.getId(),
                    "Poids: " + pr.getWeightKg() + " kg",
                    pr.getNotes(),
                    pr.getCreatedAt()));
        }

        events.sort(Comparator.comparing(TimelineEventDto::timestamp).reversed());

        List<RecommendationHistoryDto> recommendations = recRepository.findByUserIdOrderByCreatedAtDesc(user.getId())
                .stream()
                .map(r -> new RecommendationHistoryDto(r.getId(), r.getServiceType(), r.getSummary(),
                        r.getRequestPayload(), r.getResponsePayload(), r.getCreatedAt()))
                .toList();

        return new HistoryResponseDto(events, recommendations);
    }

    public record TimelineEventDto(String type, Long referenceId, String title, String details, LocalDateTime timestamp) {}
    public record RecommendationHistoryDto(Long id, String serviceType, String summary, String requestPayload, String responsePayload, LocalDateTime createdAt) {}
    public record HistoryResponseDto(List<TimelineEventDto> timeline, List<RecommendationHistoryDto> recommendations) {}
}
