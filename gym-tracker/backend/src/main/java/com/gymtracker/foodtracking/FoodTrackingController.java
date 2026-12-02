package com.gymtracker.foodtracking;

import com.gymtracker.model.User;
import com.gymtracker.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/nutrition")
@Tag(name = "Food Tracking", description = "Repas et aliments réellement consommés")
@Validated
public class FoodTrackingController {

    private final MealLogService mealLogService;
    private final FoodEntryService foodEntryService;
    private final NutritionTrackingService nutritionTrackingService;
    private final NutritionHistoryService nutritionHistoryService;
    private final NutritionGoalService nutritionGoalService;
    private final UserService userService;

    public FoodTrackingController(MealLogService mealLogService,
                                  FoodEntryService foodEntryService,
                                  NutritionTrackingService nutritionTrackingService,
                                  NutritionHistoryService nutritionHistoryService,
                                  NutritionGoalService nutritionGoalService,
                                  UserService userService) {
        this.mealLogService = mealLogService;
        this.foodEntryService = foodEntryService;
        this.nutritionTrackingService = nutritionTrackingService;
        this.nutritionHistoryService = nutritionHistoryService;
        this.nutritionGoalService = nutritionGoalService;
        this.userService = userService;
    }

    @PostMapping("/meals")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Créer un repas réel et, éventuellement, ses aliments")
    public MealLogDto createMeal(@AuthenticationPrincipal UserDetails userDetails,
                                 @Valid @RequestBody CreateMealRequest request) {
        return mealLogService.createMeal(currentUser(userDetails), request);
    }

    @GetMapping("/meals")
    public Page<MealLogDto> listMeals(@AuthenticationPrincipal UserDetails userDetails,
                                      @RequestParam(required = false) LocalDate date,
                                      @RequestParam(required = false) LocalDate from,
                                      @RequestParam(required = false) LocalDate to,
                                      @RequestParam(required = false) MealType mealType,
                                      @RequestParam(defaultValue = "0") @Min(0) int page,
                                      @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        User user = currentUser(userDetails);
        if (date != null) {
            List<MealLogDto> day = mealLogService.listForDay(user, date, mealType);
            int safePage = Math.max(0, page);
            int safeSize = Math.min(100, Math.max(1, size));
            int fromIndex = Math.min(safePage * safeSize, day.size());
            int toIndex = Math.min(fromIndex + safeSize, day.size());
            return new PageImpl<>(day.subList(fromIndex, toIndex), PageRequest.of(safePage, safeSize), day.size());
        }
        LocalDate start = from != null ? from : to != null ? to : LocalDate.now().minusDays(29);
        LocalDate end = to != null ? to : LocalDate.now();
        if (start.isAfter(end)) throw new NutritionCalculationException("from must be before or equal to to");
        Pageable pageable = PageRequest.of(page, size);
        return mealLogService.list(user, start, end, mealType, pageable);
    }

    @GetMapping("/meals/{mealId}")
    public MealLogDto getMeal(@AuthenticationPrincipal UserDetails userDetails, @PathVariable Long mealId) {
        return mealLogService.getMeal(currentUser(userDetails), mealId);
    }

    @PutMapping("/meals/{mealId}")
    public MealLogDto updateMeal(@AuthenticationPrincipal UserDetails userDetails,
                                 @PathVariable Long mealId,
                                 @Valid @RequestBody UpdateMealRequest request) {
        return mealLogService.updateMeal(currentUser(userDetails), mealId, request);
    }

    @DeleteMapping("/meals/{mealId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteMeal(@AuthenticationPrincipal UserDetails userDetails, @PathVariable Long mealId) {
        mealLogService.deleteMeal(currentUser(userDetails), mealId);
    }

    @PostMapping("/meals/{mealId}/entries")
    @ResponseStatus(HttpStatus.CREATED)
    public FoodEntryDto addFoodEntry(@AuthenticationPrincipal UserDetails userDetails,
                                     @PathVariable Long mealId,
                                     @Valid @RequestBody CreateFoodEntryRequest request) {
        return foodEntryService.addFoodEntry(currentUser(userDetails), mealId, request);
    }

    @GetMapping("/meals/{mealId}/entries")
    public List<FoodEntryDto> listFoodEntries(@AuthenticationPrincipal UserDetails userDetails, @PathVariable Long mealId) {
        return foodEntryService.listFoodEntries(currentUser(userDetails), mealId);
    }

    @GetMapping("/meals/{mealId}/entries/{entryId}")
    public FoodEntryDto getFoodEntry(@AuthenticationPrincipal UserDetails userDetails,
                                     @PathVariable Long mealId,
                                     @PathVariable Long entryId) {
        return foodEntryService.getFoodEntry(currentUser(userDetails), mealId, entryId);
    }

    @PutMapping("/meals/{mealId}/entries/{entryId}")
    public FoodEntryDto updateFoodEntry(@AuthenticationPrincipal UserDetails userDetails,
                                        @PathVariable Long mealId,
                                        @PathVariable Long entryId,
                                        @Valid @RequestBody UpdateFoodEntryRequest request) {
        return foodEntryService.updateFoodEntry(currentUser(userDetails), mealId, entryId, request);
    }

    @DeleteMapping("/meals/{mealId}/entries/{entryId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteFoodEntry(@AuthenticationPrincipal UserDetails userDetails,
                                @PathVariable Long mealId,
                                @PathVariable Long entryId) {
        foodEntryService.deleteFoodEntry(currentUser(userDetails), mealId, entryId);
    }

    @PostMapping("/meals/from-recommendation")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Convertir un plan recommandé en repas réel avec confirmation explicite")
    public MealLogDto fromRecommendation(@AuthenticationPrincipal UserDetails userDetails,
                                         @Valid @RequestBody MealFromRecommendationRequest request) {
        return mealLogService.fromRecommendation(currentUser(userDetails), request);
    }

    @GetMapping("/daily-summary")
    public DailyNutritionSummaryDto dailySummary(@AuthenticationPrincipal UserDetails userDetails,
                                                 @RequestParam(required = false) LocalDate date,
                                                 @RequestParam(defaultValue = "UTC") String timezone) {
        return nutritionTrackingService.dailySummary(currentUser(userDetails), date, timezone);
    }

    @GetMapping("/history")
    public Page<NutritionHistoryDto> history(@AuthenticationPrincipal UserDetails userDetails,
                                             @RequestParam(required = false) LocalDate from,
                                             @RequestParam(required = false) LocalDate to,
                                             @RequestParam(required = false) NutritionHistoryPeriod period,
                                             @RequestParam(defaultValue = "UTC") String timezone,
                                             @RequestParam(defaultValue = "0") @Min(0) int page,
                                             @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
        return nutritionHistoryService.getHistory(currentUser(userDetails), from, to, period, timezone, PageRequest.of(page, size));
    }

    @GetMapping("/goals")
    public NutritionGoalDto goals(@AuthenticationPrincipal UserDetails userDetails,
                                  @RequestParam(defaultValue = "UTC") String timezone) {
        LocalDate today = LocalDate.now(nutritionTrackingService.parseZone(timezone));
        return nutritionGoalService.getActiveGoal(currentUser(userDetails), today).orElse(null);
    }

    @PutMapping("/goals")
    public NutritionGoalDto updateGoals(@AuthenticationPrincipal UserDetails userDetails,
                                        @Valid @RequestBody UpdateNutritionGoalRequest request) {
        return nutritionGoalService.updateGoal(currentUser(userDetails), request);
    }

    private User currentUser(UserDetails userDetails) {
        return userService.getUserByEmail(userDetails.getUsername());
    }
}
