package com.gymtracker.workoutplan;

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
@Tag(name = "Workout Plans", description = "Programmes d'entraînement manuels et générés par l'IA")
public class WorkoutPlanController {

    private final WorkoutPlanService workoutPlanService;
    private final UserService userService;

    public WorkoutPlanController(WorkoutPlanService workoutPlanService, UserService userService) {
        this.workoutPlanService = workoutPlanService;
        this.userService = userService;
    }

    @GetMapping("/api/workout-plans")
    @Operation(summary = "Lister les programmes d'entraînement de l'utilisateur")
    public ResponseEntity<List<WorkoutPlanService.WorkoutPlanDto>> getPlans(@AuthenticationPrincipal UserDetails userDetails) {
        User user = userService.getUserByEmail(userDetails.getUsername());
        return ResponseEntity.ok(workoutPlanService.getPlans(user));
    }

    @GetMapping("/api/workout-plans/{id}")
    @Operation(summary = "Consulter un programme d'entraînement par ID")
    public ResponseEntity<WorkoutPlanService.WorkoutPlanDto> getPlanById(@AuthenticationPrincipal UserDetails userDetails,
                                                                         @PathVariable Long id) {
        User user = userService.getUserByEmail(userDetails.getUsername());
        return ResponseEntity.ok(workoutPlanService.getPlanById(user, id));
    }

    @PostMapping("/api/workout-plans")
    @Operation(summary = "Créer un programme d'entraînement")
    public ResponseEntity<WorkoutPlanService.WorkoutPlanDto> createPlan(@AuthenticationPrincipal UserDetails userDetails,
                                                                        @Valid @RequestBody WorkoutPlanService.WorkoutPlanDto dto) {
        User user = userService.getUserByEmail(userDetails.getUsername());
        return ResponseEntity.ok(workoutPlanService.createPlan(user, dto));
    }

    @DeleteMapping("/api/workout-plans/{id}")
    @Operation(summary = "Supprimer un programme d'entraînement")
    public ResponseEntity<Void> deletePlan(@AuthenticationPrincipal UserDetails userDetails,
                                           @PathVariable Long id) {
        User user = userService.getUserByEmail(userDetails.getUsername());
        workoutPlanService.deletePlan(user, id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/api/workouts/generate")
    @Operation(summary = "Générer et sauvegarder un programme d'entraînement via l'IA (NLP + Recommandation)")
    public ResponseEntity<WorkoutPlanService.WorkoutPlanDto> generateWorkout(@AuthenticationPrincipal UserDetails userDetails,
                                                                             @Valid @RequestBody WorkoutPlanService.GenerateWorkoutRequestDto dto) {
        User user = userService.getUserByEmail(userDetails.getUsername());
        return ResponseEntity.ok(workoutPlanService.generatePlanWithAi(user, dto));
    }
}
