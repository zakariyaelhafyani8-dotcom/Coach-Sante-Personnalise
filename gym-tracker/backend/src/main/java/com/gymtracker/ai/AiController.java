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
@Tag(name = "AI Coach & Recommendations", description = "Gateway to the 4 FastAPI AI services (NLP, Exercises, Nutrition, Lifestyle)")
public class AiController {

    private final AiOrchestrationService aiService;
    private final UserService userService;

    public AiController(AiOrchestrationService aiService, UserService userService) {
        this.aiService = aiService;
        this.userService = userService;
    }

    @PostMapping("/coach")
    @Operation(summary = "Send a natural-language request (English) to the AI Coach (NLP -> Exercise Recommendation)")
    public ResponseEntity<AiDtos.CoachResponseDto> coach(@AuthenticationPrincipal UserDetails userDetails,
                                                         @Valid @RequestBody AiDtos.CoachRequest request) {
        User user = userService.getUserByEmail(userDetails.getUsername());
        return ResponseEntity.ok(aiService.coach(user, request));
    }

    @GetMapping("/chat")
    @Operation(summary = "Get the conversation history with the AI Coach")
    public ResponseEntity<List<AiDtos.ChatMessageDto>> getChat(@AuthenticationPrincipal UserDetails userDetails) {
        User user = userService.getUserByEmail(userDetails.getUsername());
        return ResponseEntity.ok(aiService.getChatHistory(user));
    }

    @PostMapping("/exercises/recommend")
    @Operation(summary = "Recommend personalized exercises via AI")
    public ResponseEntity<AiDtos.ExerciseRecResponseDto> recommendExercises(@AuthenticationPrincipal UserDetails userDetails,
                                                                            @Valid @RequestBody AiDtos.ExerciseRecommendRequest request) {
        User user = userService.getUserByEmail(userDetails.getUsername());
        return ResponseEntity.ok(aiService.recommendExercises(user, request));
    }

    @PostMapping("/nutrition/recommend")
    @Operation(summary = "Recommend foods suited to the profile and goals")
    public ResponseEntity<AiDtos.NutritionRecResponseDto> recommendNutrition(@AuthenticationPrincipal UserDetails userDetails,
                                                                             @Valid @RequestBody AiDtos.NutritionRecommendRequest request) {
        User user = userService.getUserByEmail(userDetails.getUsername());
        return ResponseEntity.ok(aiService.recommendNutrition(user, request));
    }

    @PostMapping("/lifestyle/analyze")
    @Operation(summary = "Analyze lifestyle (sleep, stress, activity, steps) via K-Means")
    public ResponseEntity<AiDtos.LifestyleAnalyzeResponseDto> analyzeLifestyle(@AuthenticationPrincipal UserDetails userDetails,
                                                                               @Valid @RequestBody AiDtos.LifestyleAnalyzeRequest request) {
        User user = userService.getUserByEmail(userDetails.getUsername());
        return ResponseEntity.ok(aiService.analyzeLifestyle(user, request));
    }

    @GetMapping("/health")
    @Operation(summary = "Check the health of the 4 internal AI microservices")
    public ResponseEntity<Map<String, Object>> health() {
        return ResponseEntity.ok(aiService.checkHealth());
    }
}
