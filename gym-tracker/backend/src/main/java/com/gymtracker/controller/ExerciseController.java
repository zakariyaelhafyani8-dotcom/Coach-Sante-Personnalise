package com.gymtracker.controller;

import com.gymtracker.dto.ExerciseDto;
import com.gymtracker.model.MuscleGroup;
import com.gymtracker.model.User;
import com.gymtracker.service.ExerciseService;
import com.gymtracker.service.UserService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/exercises")
public class ExerciseController {

    private final ExerciseService exerciseService;
    private final UserService userService;

    public ExerciseController(ExerciseService exerciseService, UserService userService) {
        this.exerciseService = exerciseService;
        this.userService = userService;
    }

    @GetMapping
    public ResponseEntity<List<ExerciseDto>> getExercises(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam(required = false) MuscleGroup muscleGroup,
            @RequestParam(required = false) String search) {

        User user = userDetails != null ? userService.getUserByEmail(userDetails.getUsername()) : null;
        return ResponseEntity.ok(exerciseService.getExercises(user, muscleGroup, search));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ExerciseDto> getExerciseById(@PathVariable Long id) {
        return ResponseEntity.ok(exerciseService.getExerciseById(id));
    }

    @PostMapping
    public ResponseEntity<ExerciseDto> createCustomExercise(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody ExerciseDto dto) {

        User user = userService.getUserByEmail(userDetails.getUsername());
        return ResponseEntity.ok(exerciseService.createCustomExercise(user, dto));
    }

    @GetMapping("/muscle-groups")
    public ResponseEntity<List<Map<String, String>>> getMuscleGroups() {
        List<Map<String, String>> groups = Arrays.stream(MuscleGroup.values())
                .map(mg -> {
                    Map<String, String> map = new HashMap<>();
                    map.put("key", mg.name());
                    map.put("name", mg.getDisplayName());
                    return map;
                })
                .collect(Collectors.toList());
        return ResponseEntity.ok(groups);
    }
}
