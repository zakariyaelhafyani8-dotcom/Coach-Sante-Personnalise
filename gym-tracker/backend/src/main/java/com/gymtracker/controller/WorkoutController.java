package com.gymtracker.controller;

import com.gymtracker.dto.WorkoutSessionDto;
import com.gymtracker.model.User;
import com.gymtracker.service.UserService;
import com.gymtracker.service.WorkoutService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/workouts")
public class WorkoutController {

    private final WorkoutService workoutService;
    private final UserService userService;

    public WorkoutController(WorkoutService workoutService, UserService userService) {
        this.workoutService = workoutService;
        this.userService = userService;
    }

    @GetMapping
    public ResponseEntity<List<WorkoutSessionDto>> getWorkouts(@AuthenticationPrincipal UserDetails userDetails) {
        User user = userService.getUserByEmail(userDetails.getUsername());
        return ResponseEntity.ok(workoutService.getUserWorkouts(user));
    }

    @GetMapping("/{id}")
    public ResponseEntity<WorkoutSessionDto> getWorkoutById(@AuthenticationPrincipal UserDetails userDetails,
                                                           @PathVariable Long id) {
        User user = userService.getUserByEmail(userDetails.getUsername());
        return ResponseEntity.ok(workoutService.getWorkoutById(id, user));
    }

    @PostMapping
    public ResponseEntity<WorkoutSessionDto> createWorkout(@AuthenticationPrincipal UserDetails userDetails,
                                                          @Valid @RequestBody WorkoutSessionDto dto) {
        User user = userService.getUserByEmail(userDetails.getUsername());
        return ResponseEntity.ok(workoutService.saveWorkout(user, dto));
    }

    @PutMapping("/{id}")
    public ResponseEntity<WorkoutSessionDto> updateWorkout(@AuthenticationPrincipal UserDetails userDetails,
                                                          @PathVariable Long id,
                                                          @Valid @RequestBody WorkoutSessionDto dto) {
        User user = userService.getUserByEmail(userDetails.getUsername());
        dto.setId(id);
        return ResponseEntity.ok(workoutService.saveWorkout(user, dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteWorkout(@AuthenticationPrincipal UserDetails userDetails,
                                             @PathVariable Long id) {
        User user = userService.getUserByEmail(userDetails.getUsername());
        workoutService.deleteWorkout(id, user);
        return ResponseEntity.noContent().build();
    }
}
