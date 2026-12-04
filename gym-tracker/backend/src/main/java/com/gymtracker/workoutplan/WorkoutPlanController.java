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
@Tag(name = "Workout Plans", description = "Manual and AI-generated workout programs")
public class WorkoutPlanController {

    private final WorkoutPlanService workoutPlanService;
    private final UserService userService;

    public WorkoutPlanController(WorkoutPlanService workoutPlanService, UserService userService) {
        this.workoutPlanService = workoutPlanService;
        this.userService = userService;
    }

    @GetMapping("/api/workout-plans")
    @Operation(summary = "List the user's workout programs")
    public ResponseEntity<List<WorkoutPlanService.WorkoutPlanDto>> getPlans(@AuthenticationPrincipal UserDetails userDetails) {
        User user = userService.getUserByEmail(userDetails.getUsername());
        return ResponseEntity.ok(workoutPlanService.getPlans(user));
    }

    @GetMapping("/api/workout-plans/{id}")
    @Operation(summary = "Get a workout program by ID")
    public ResponseEntity<WorkoutPlanService.WorkoutPlanDto> getPlanById(@AuthenticationPrincipal UserDetails userDetails,
                                                                         @PathVariable Long id) {
        User user = userService.getUserByEmail(userDetails.getUsername());
        return ResponseEntity.ok(workoutPlanService.getPlanById(user, id));
    }

    @PostMapping("/api/workout-plans")
    @Operation(summary = "Create a workout program")
    public ResponseEntity<WorkoutPlanService.WorkoutPlanDto> createPlan(@AuthenticationPrincipal UserDetails userDetails,
                                                                        @Valid @RequestBody WorkoutPlanService.WorkoutPlanDto dto) {
        User user = userService.getUserByEmail(userDetails.getUsername());
        return ResponseEntity.ok(workoutPlanService.createPlan(user, dto));
    }

    @DeleteMapping("/api/workout-plans/{id}")
    @Operation(summary = "Delete a workout program")
    public ResponseEntity<Void> deletePlan(@AuthenticationPrincipal UserDetails userDetails,
                                           @PathVariable Long id) {
        User user = userService.getUserByEmail(userDetails.getUsername());
        workoutPlanService.deletePlan(user, id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/api/workouts/generate")
    @Operation(summary = "Generate and save a workout program via AI (NLP + recommendation)")
    public ResponseEntity<WorkoutPlanService.WorkoutPlanDto> generateWorkout(@AuthenticationPrincipal UserDetails userDetails,
                                                                             @Valid @RequestBody WorkoutPlanService.GenerateWorkoutRequestDto dto) {
        User user = userService.getUserByEmail(userDetails.getUsername());
        return ResponseEntity.ok(workoutPlanService.generatePlanWithAi(user, dto));
    }
}
