package com.gymtracker.nutrition;

import com.gymtracker.ai.AiDtos;
import com.gymtracker.ai.AiOrchestrationService;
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

@RestController
@RequestMapping("/api/nutrition")
@Tag(name = "Nutrition", description = "Food catalog and saved nutrition plans")
public class NutritionController {

    private final NutritionService nutritionService;
    private final AiOrchestrationService aiOrchestrationService;
    private final UserService userService;

    public NutritionController(NutritionService nutritionService,
                               AiOrchestrationService aiOrchestrationService,
                               UserService userService) {
        this.nutritionService = nutritionService;
        this.aiOrchestrationService = aiOrchestrationService;
        this.userService = userService;
    }

    @GetMapping("/foods")
    @Operation(summary = "List available foods")
    public ResponseEntity<List<FoodItem>> getFoods(@AuthenticationPrincipal UserDetails userDetails,
                                                   @RequestParam(required = false) String category,
                                                   @RequestParam(required = false) String search) {
        User user = userService.getUserByEmail(userDetails.getUsername());
        return ResponseEntity.ok(nutritionService.getFoods(user, category, search));
    }

    @GetMapping("/plans")
    @Operation(summary = "List the user's nutrition plans")
    public ResponseEntity<List<NutritionService.NutritionPlanDto>> getPlans(@AuthenticationPrincipal UserDetails userDetails) {
        User user = userService.getUserByEmail(userDetails.getUsername());
        return ResponseEntity.ok(nutritionService.getUserPlans(user));
    }

    @PostMapping("/plans/generate")
    @Operation(summary = "Generate a nutrition recommendation for 1 day or 1 week")
    public ResponseEntity<AiDtos.NutritionPlanRecResponseDto> generatePlan(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody AiDtos.NutritionPlanGenerateRequest request) {
        User user = userService.getUserByEmail(userDetails.getUsername());
        return ResponseEntity.ok(aiOrchestrationService.generateNutritionPlan(user, request));
    }

    @PostMapping("/plans")
    @Operation(summary = "Save a nutrition plan")
    public ResponseEntity<NutritionService.NutritionPlanDto> createPlan(@AuthenticationPrincipal UserDetails userDetails,
                                                                        @Valid @RequestBody NutritionService.NutritionPlanDto dto) {
        User user = userService.getUserByEmail(userDetails.getUsername());
        return ResponseEntity.ok(nutritionService.createPlan(user, dto));
    }

    @DeleteMapping("/plans/{id}")
    @Operation(summary = "Delete a nutrition plan")
    public ResponseEntity<Void> deletePlan(@AuthenticationPrincipal UserDetails userDetails,
                                           @PathVariable Long id) {
        User user = userService.getUserByEmail(userDetails.getUsername());
        nutritionService.deletePlan(user, id);
        return ResponseEntity.noContent().build();
    }
}
