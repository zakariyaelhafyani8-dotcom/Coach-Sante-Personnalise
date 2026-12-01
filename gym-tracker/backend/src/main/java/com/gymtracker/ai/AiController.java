package com.gymtracker.ai;

import com.gymtracker.model.User;
import com.gymtracker.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/ai")
@Tag(name = "AI Coach & Recommendations", description = "Passerelle vers les 4 services IA FastAPI (NLP, Exercices, Nutrition, Lifestyle)")
public class AiController {

    private final AiOrchestrationService aiService;
    private final UserService userService;

    public AiController(AiOrchestrationService aiService, UserService userService) {
        this.aiService = aiService;
        this.userService = userService;
    }

    @PostMapping("/coach")
    @Operation(summary = "Envoyer une requête en langage naturel (anglais) au Coach IA (NLP -> Exercise Recommendation)")
    public ResponseEntity<AiDtos.CoachResponseDto> coach(@AuthenticationPrincipal UserDetails userDetails,
                                                         @Valid @RequestBody AiDtos.CoachRequest request) {
        User user = userService.getUserByEmail(userDetails.getUsername());
        return ResponseEntity.ok(aiService.coach(user, request));
    }

    @GetMapping("/chat")
    @Operation(summary = "Récupérer l'historique conversationnel avec le Coach IA")
    public ResponseEntity<List<AiDtos.ChatMessageDto>> getChat(@AuthenticationPrincipal UserDetails userDetails) {
        User user = userService.getUserByEmail(userDetails.getUsername());
        return ResponseEntity.ok(aiService.getChatHistory(user));
    }

    @PostMapping("/exercises/recommend")
    @Operation(summary = "Recommander des exercices personnalisés via l'IA")
    public ResponseEntity<AiDtos.ExerciseRecResponseDto> recommendExercises(@AuthenticationPrincipal UserDetails userDetails,
                                                                            @Valid @RequestBody AiDtos.ExerciseRecommendRequest request) {
        User user = userService.getUserByEmail(userDetails.getUsername());
        return ResponseEntity.ok(aiService.recommendExercises(user, request));
    }

    @PostMapping("/nutrition/recommend")
    @Operation(summary = "Recommander des aliments adaptés au profil et aux objectifs")
    public ResponseEntity<AiDtos.NutritionRecResponseDto> recommendNutrition(@AuthenticationPrincipal UserDetails userDetails,
                                                                             @Valid @RequestBody AiDtos.NutritionRecommendRequest request) {
        User user = userService.getUserByEmail(userDetails.getUsername());
        return ResponseEntity.ok(aiService.recommendNutrition(user, request));
    }

    @PostMapping("/lifestyle/analyze")
    @Operation(summary = "Analyser le mode de vie (sommeil, stress, activité, pas) via K-Means")
    public ResponseEntity<AiDtos.LifestyleAnalyzeResponseDto> analyzeLifestyle(@AuthenticationPrincipal UserDetails userDetails,
                                                                               @Valid @RequestBody AiDtos.LifestyleAnalyzeRequest request) {
        User user = userService.getUserByEmail(userDetails.getUsername());
        return ResponseEntity.ok(aiService.analyzeLifestyle(user, request));
    }

    @GetMapping("/health")
    @Operation(summary = "Vérifier l'état de santé des 4 microservices IA internes")
    public ResponseEntity<Map<String, Object>> health() {
        return ResponseEntity.ok(aiService.checkHealth());
    }
}
