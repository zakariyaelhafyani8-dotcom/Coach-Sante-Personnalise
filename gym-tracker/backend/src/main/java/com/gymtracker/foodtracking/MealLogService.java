package com.gymtracker.foodtracking;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gymtracker.food.FoodNotFoundException;
import com.gymtracker.model.User;
import com.gymtracker.nutrition.FoodItem;
import com.gymtracker.nutrition.FoodItemRepository;
import com.gymtracker.nutrition.FoodSourceType;
import com.gymtracker.nutrition.MealItem;
import com.gymtracker.nutrition.MealItemRepository;
import com.gymtracker.nutrition.NutritionPlan;
import com.gymtracker.nutrition.NutritionPlanRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class MealLogService {

    private final MealLogRepository mealLogRepository;
    private final FoodEntryService foodEntryService;
    private final FoodEntryRepository foodEntryRepository;
    private final FoodItemRepository foodItemRepository;
    private final NutritionPlanRepository nutritionPlanRepository;
    private final MealItemRepository mealItemRepository;
    private final ObjectMapper objectMapper;

    public MealLogService(MealLogRepository mealLogRepository,
                          FoodEntryService foodEntryService,
                          FoodEntryRepository foodEntryRepository,
                          FoodItemRepository foodItemRepository,
                          NutritionPlanRepository nutritionPlanRepository,
                          MealItemRepository mealItemRepository,
                          ObjectMapper objectMapper) {
        this.mealLogRepository = mealLogRepository;
        this.foodEntryService = foodEntryService;
        this.foodEntryRepository = foodEntryRepository;
        this.foodItemRepository = foodItemRepository;
        this.nutritionPlanRepository = nutritionPlanRepository;
        this.mealItemRepository = mealItemRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public MealLogDto createMeal(User user, CreateMealRequest request) {
        MealLog mealLog = new MealLog();
        mealLog.setUser(user);
        mealLog.setMealType(request.getMealType());
        mealLog.setMealDate(request.getMealDate());
        mealLog.setMealTime(request.getMealTime());
        mealLog.setNotes(trimOrNull(request.getNotes()));

        MealLog saved = mealLogRepository.save(mealLog);
        List<CreateFoodEntryRequest> entries = request.getEntries() != null ? request.getEntries() : List.of();
        for (CreateFoodEntryRequest entryRequest : entries) {
            foodEntryService.addFoodEntry(user, saved.getId(), entryRequest);
        }
        MealLog result = requireOwnedMeal(user, saved.getId());
        return MealLogDtoMapper.toDto(result, objectMapper);
    }

    @Transactional(readOnly = true)
    public MealLogDto getMeal(User user, Long mealLogId) {
        return MealLogDtoMapper.toDto(requireOwnedMeal(user, mealLogId), objectMapper);
    }

    @Transactional(readOnly = true)
    public List<MealLogDto> listForDay(User user, LocalDate mealDate, MealType mealType) {
        List<MealLog> logs = mealType != null
                ? mealLogRepository.findByUserIdAndMealDateAndMealTypeOrderByMealTimeAscCreatedAtAsc(user.getId(), mealDate, mealType)
                : mealLogRepository.findByUserIdAndMealDateOrderByMealTimeAscCreatedAtAsc(user.getId(), mealDate);
        return logs.stream().map(log -> MealLogDtoMapper.toDto(log, objectMapper)).toList();
    }

    @Transactional(readOnly = true)
    public Page<MealLogDto> list(User user,
                                 LocalDate from,
                                 LocalDate to,
                                 MealType mealType,
                                 Pageable pageable) {
        Page<MealLog> result = mealType != null
                ? mealLogRepository.findByUserIdAndMealDateBetweenAndMealType(user.getId(), from, to, mealType, pageable)
                : mealLogRepository.findByUserIdAndMealDateBetween(user.getId(), from, to, pageable);
        return result.map(log -> MealLogDtoMapper.toDto(log, objectMapper));
    }

    @Transactional
    public MealLogDto updateMeal(User user, Long mealLogId, UpdateMealRequest request) {
        MealLog mealLog = requireOwnedMeal(user, mealLogId);
        mealLog.setMealType(request.getMealType());
        mealLog.setMealDate(request.getMealDate());
        mealLog.setMealTime(request.getMealTime());
        mealLog.setNotes(trimOrNull(request.getNotes()));
        MealLog saved = mealLogRepository.save(mealLog);
        return MealLogDtoMapper.toDto(saved, objectMapper);
    }

    @Transactional
    public void deleteMeal(User user, Long mealLogId) {
        MealLog mealLog = requireOwnedMeal(user, mealLogId);
        mealLogRepository.delete(mealLog);
    }

    @Transactional
    public MealLogDto fromRecommendation(User user, MealFromRecommendationRequest request) {
        if (!Boolean.TRUE.equals(request.getConfirmed())) throw new MealLogConflictException("Confirmation is required");
        Long planId = request.effectivePlanId();
        if (planId == null) throw new MealNotFoundException("Nutrition plan not found");
        NutritionPlan plan = nutritionPlanRepository.findById(planId)
                .orElseThrow(() -> new MealNotFoundException("Nutrition plan not found: " + planId));
        if (!plan.getUser().getId().equals(user.getId())) throw new SecurityException("Unauthorized access to nutrition plan");

        MealLog mealLog = new MealLog();
        mealLog.setUser(user);
        mealLog.setMealType(request.getMealType());
        mealLog.setMealDate(request.getMealDate());
        mealLog.setMealTime(request.getMealTime());
        mealLog.setNotes(trimOrNull(request.getNotes()));
        mealLog.setSourceNutritionPlanId(plan.getId());
        MealLog saved = mealLogRepository.save(mealLog);

        for (RecommendationEntry entryRequest : request.getEntries()) {
            MealItem recommendation = mealItemRepository.findByIdAndNutritionPlanId(entryRequest.getMealItemId(), plan.getId())
                    .orElseThrow(() -> new MealNotFoundException("Recommended meal item not found: " + entryRequest.getMealItemId()));
            if (foodEntryRepository.findBySourceMealItemId(entryRequest.getMealItemId()).isPresent()) {
                throw new MealLogConflictException("Recommended meal item already converted: " + entryRequest.getMealItemId());
            }
            FoodItem foodItem = foodItemRepository.findById(entryRequest.getFoodId())
                    .orElseThrow(() -> new FoodNotFoundException("Food not found: " + entryRequest.getFoodId()));
            if (foodItem.getSourceType() == FoodSourceType.CUSTOM
                    && (foodItem.getOwnerUserId() == null || !foodItem.getOwnerUserId().equals(user.getId()))) {
                throw new SecurityException("Unauthorized access to food");
            }
            foodEntryService.addConvertedEntry(user, saved, foodItem,
                    entryRequest.getQuantity(), entryRequest.getUnit(), entryRequest.getMealItemId());
        }
        mealLogRepository.save(saved);
        return MealLogDtoMapper.toDto(requireOwnedMeal(user, saved.getId()), objectMapper);
    }

    @Transactional(readOnly = true)
    public MealLog requireOwnedMeal(User user, Long mealLogId) {
        return mealLogRepository.findWithEntriesByIdAndUserId(mealLogId, user.getId())
                .or(() -> mealLogRepository.findById(mealLogId).map(mealLog -> {
                    if (!mealLog.getUser().getId().equals(user.getId())) throw new SecurityException("Unauthorized access to meal log");
                    return mealLog;
                }))
                .orElseThrow(() -> new MealNotFoundException("Meal log not found: " + mealLogId));
    }

    private String trimOrNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
