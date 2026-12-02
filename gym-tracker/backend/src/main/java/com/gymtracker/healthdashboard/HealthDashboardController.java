package com.gymtracker.healthdashboard;

import com.gymtracker.foodtracking.NutritionHistoryPeriod;
import com.gymtracker.model.User;
import com.gymtracker.service.UserService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Pattern;import jakarta.validation.constraints.Size;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/health-dashboard")
@Tag(name = "Health Dashboard", description = "Read-only health data aggregation")
@Validated
public class HealthDashboardController {

    private final HealthDashboardService healthDashboardService;
    private final HealthOverviewService healthOverviewService;
    private final HealthNutritionAggregationService healthNutritionAggregationService;
    private final HealthWorkoutAggregationService healthWorkoutAggregationService;
    private final HealthBodyProgressService healthBodyProgressService;
    private final HealthGoalService healthGoalService;
    private final HealthAdherenceService healthAdherenceService;
    private final HealthTrendService healthTrendService;
    private final HealthInsightService healthInsightService;
    private final HealthPeriodResolver healthPeriodResolver;
    private final UserService userService;

    public HealthDashboardController(HealthDashboardService healthDashboardService,
                                     HealthOverviewService healthOverviewService,
                                     HealthNutritionAggregationService healthNutritionAggregationService,
                                     HealthWorkoutAggregationService healthWorkoutAggregationService,
                                     HealthBodyProgressService healthBodyProgressService,
                                     HealthGoalService healthGoalService,
                                     HealthAdherenceService healthAdherenceService,
                                     HealthTrendService healthTrendService,
                                     HealthInsightService healthInsightService,
                                     HealthPeriodResolver healthPeriodResolver,
                                     UserService userService) {
        this.healthDashboardService = healthDashboardService;
        this.healthOverviewService = healthOverviewService;
        this.healthNutritionAggregationService = healthNutritionAggregationService;
        this.healthWorkoutAggregationService = healthWorkoutAggregationService;
        this.healthBodyProgressService = healthBodyProgressService;
        this.healthGoalService = healthGoalService;
        this.healthAdherenceService = healthAdherenceService;
        this.healthTrendService = healthTrendService;
        this.healthInsightService = healthInsightService;
        this.healthPeriodResolver = healthPeriodResolver;
        this.userService = userService;
    }

    @GetMapping
    public HealthDashboardDto dashboard(@AuthenticationPrincipal UserDetails userDetails,
                                        @RequestParam(required = false) LocalDate from,
                                        @RequestParam(required = false) LocalDate to,
                                        @RequestParam(required = false) NutritionHistoryPeriod period,
                                        @RequestParam(required = false) String timezone) {
        HealthPeriodResolver.HealthPeriod resolved = healthPeriodResolver.resolve(from, to, period, timezone, null);
        return healthDashboardService.dashboard(currentUser(userDetails), resolved, zone(timezone, resolved));
    }

    @GetMapping("/overview")
    public HealthOverviewDto overview(@AuthenticationPrincipal UserDetails userDetails,
                                      @RequestParam(required = false) LocalDate from,
                                      @RequestParam(required = false) LocalDate to,
                                      @RequestParam(required = false) NutritionHistoryPeriod period,
                                      @RequestParam(required = false) String timezone) {
        HealthPeriodResolver.HealthPeriod resolved = healthPeriodResolver.resolve(from, to, period, timezone, null);
        return healthOverviewService.overview(currentUser(userDetails), resolved, zone(timezone, resolved));
    }

    @GetMapping("/nutrition")
    public HealthNutritionSummaryDto nutrition(@AuthenticationPrincipal UserDetails userDetails,
                                               @RequestParam(required = false) LocalDate from,
                                               @RequestParam(required = false) LocalDate to,
                                               @RequestParam(required = false) NutritionHistoryPeriod period,
                                               @RequestParam(required = false) String timezone) {
        HealthPeriodResolver.HealthPeriod resolved = healthPeriodResolver.resolve(from, to, period, timezone, null);
        return healthNutritionAggregationService.aggregate(currentUser(userDetails), resolved, zone(timezone, resolved));
    }

    @GetMapping("/workouts")
    public HealthWorkoutSummaryDto workouts(@AuthenticationPrincipal UserDetails userDetails,
                                            @RequestParam(required = false) LocalDate from,
                                            @RequestParam(required = false) LocalDate to,
                                            @RequestParam(required = false) NutritionHistoryPeriod period,
                                            @RequestParam(required = false) String timezone) {
        HealthPeriodResolver.HealthPeriod resolved = healthPeriodResolver.resolve(from, to, period, timezone, null);
        return healthWorkoutAggregationService.aggregate(currentUser(userDetails), resolved);
    }

    @GetMapping("/body-progress")
    public HealthBodyProgressDto bodyProgress(@AuthenticationPrincipal UserDetails userDetails,
                                              @RequestParam(required = false) LocalDate from,
                                              @RequestParam(required = false) LocalDate to,
                                              @RequestParam(required = false) NutritionHistoryPeriod period,
                                              @RequestParam(required = false) String timezone) {
        HealthPeriodResolver.HealthPeriod resolved = healthPeriodResolver.resolve(from, to, period, timezone, null);
        return healthBodyProgressService.aggregate(currentUser(userDetails), resolved);
    }

    @GetMapping("/goals")
    public HealthGoalsSummaryDto goals(@AuthenticationPrincipal UserDetails userDetails,
                                       @RequestParam(required = false) LocalDate from,
                                       @RequestParam(required = false) LocalDate to,
                                       @RequestParam(required = false) NutritionHistoryPeriod period,
                                       @RequestParam(required = false) String timezone) {
        HealthPeriodResolver.HealthPeriod resolved = healthPeriodResolver.resolve(from, to, period, timezone, null);
        return healthGoalService.aggregate(currentUser(userDetails), resolved.end(), resolved);
    }

    @GetMapping("/adherence")
    public HealthAdherenceDto adherence(@AuthenticationPrincipal UserDetails userDetails,
                                        @RequestParam(required = false) LocalDate from,
                                        @RequestParam(required = false) LocalDate to,
                                        @RequestParam(required = false) NutritionHistoryPeriod period,
                                        @RequestParam(required = false) String timezone) {
        HealthPeriodResolver.HealthPeriod resolved = healthPeriodResolver.resolve(from, to, period, timezone, null);
        return healthAdherenceService.aggregate(currentUser(userDetails), resolved);
    }

    @GetMapping("/trends")
    public HealthTrendsResponseDto trends(@AuthenticationPrincipal UserDetails userDetails,
                                          @RequestParam(required = false) LocalDate from,
                                          @RequestParam(required = false) LocalDate to,
                                          @RequestParam(required = false) NutritionHistoryPeriod period,
                                          @RequestParam(required = false) String timezone,
                                          @RequestParam(required = false) @Size(max = 12) List<String> metrics) {
        HealthPeriodResolver.HealthPeriod resolved = healthPeriodResolver.resolve(from, to, period, timezone, null);
        return healthTrendService.trends(currentUser(userDetails), resolved, metrics, zone(timezone, resolved));
    }

    @GetMapping("/insights")
    public HealthInsightsResponseDto insights(@AuthenticationPrincipal UserDetails userDetails,
                                              @RequestParam(required = false) LocalDate from,
                                              @RequestParam(required = false) LocalDate to,
                                              @RequestParam(required = false) NutritionHistoryPeriod period,
                                              @RequestParam(required = false) String timezone) {
        HealthPeriodResolver.HealthPeriod resolved = healthPeriodResolver.resolve(from, to, period, timezone, null);
        return healthInsightService.insights(currentUser(userDetails), resolved, zone(timezone, resolved));
    }

    private User currentUser(UserDetails userDetails) { return userService.getUserByEmail(userDetails.getUsername()); }
    private String zone(String timezone, HealthPeriodResolver.HealthPeriod resolved) { return resolved.zone().getId(); }
}
