package com.gymtracker.controller;

import com.gymtracker.dto.AnalyticsResponseDto;
import com.gymtracker.model.MuscleGroup;
import com.gymtracker.model.User;
import com.gymtracker.service.AnalyticsService;
import com.gymtracker.service.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {

    private final AnalyticsService analyticsService;
    private final UserService userService;

    public AnalyticsController(AnalyticsService analyticsService, UserService userService) {
        this.analyticsService = analyticsService;
        this.userService = userService;
    }

    @GetMapping
    public ResponseEntity<AnalyticsResponseDto> getAnalytics(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam(required = false) MuscleGroup muscleGroup,
            @RequestParam(defaultValue = "MONTH") String period) {

        User user = userService.getUserByEmail(userDetails.getUsername());
        return ResponseEntity.ok(analyticsService.getAnalytics(user, muscleGroup, period));
    }
}
