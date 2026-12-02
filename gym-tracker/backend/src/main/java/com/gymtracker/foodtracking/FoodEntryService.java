package com.gymtracker.foodtracking;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gymtracker.food.FoodNotFoundException;
import com.gymtracker.model.User;
import com.gymtracker.nutrition.FoodItem;
import com.gymtracker.nutrition.FoodItemRepository;
import com.gymtracker.nutrition.FoodSourceType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
public class FoodEntryService {

    private final FoodEntryRepository foodEntryRepository;
    private final MealLogRepository mealLogRepository;
    private final FoodItemRepository foodItemRepository;
    private final NutritionCalculationService nutritionCalculationService;
    private final ObjectMapper objectMapper;

    public FoodEntryService(FoodEntryRepository foodEntryRepository,
                            MealLogRepository mealLogRepository,
                            FoodItemRepository foodItemRepository,
                            NutritionCalculationService nutritionCalculationService,
                            ObjectMapper objectMapper) {
        this.foodEntryRepository = foodEntryRepository;
        this.mealLogRepository = mealLogRepository;
        this.foodItemRepository = foodItemRepository;
        this.nutritionCalculationService = nutritionCalculationService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public FoodEntryDto addFoodEntry(User user, Long mealLogId, CreateFoodEntryRequest request) {
        MealLog mealLog = requireOwnedMeal(user, mealLogId);
        FoodItem foodItem = requireAccessibleFood(user, request.getFoodId());
        NutritionCalculation calculation = nutritionCalculationService.calculate(foodItem, request.getQuantity(), request.getUnit());

        FoodEntry entry = new FoodEntry();
        entry.setMealLog(mealLog);
        entry.setFoodItem(foodItem);
        entry.setFoodNameSnapshot(foodItem.getName());
        entry.setNutritionBasis(calculation.nutritionBasis());
        entry.setNutritionSnapshot(calculation.nutritionSnapshotJson());
        applyCalculation(entry, calculation);

        FoodEntry saved = foodEntryRepository.save(entry);
        mealLog.addFoodEntry(saved);
        mealLogRepository.save(mealLog);
        return FoodEntryDtoMapper.toDto(saved, objectMapper);
    }

    @Transactional(readOnly = true)
    public FoodEntryDto getFoodEntry(User user, Long mealLogId, Long entryId) {
        requireOwnedMeal(user, mealLogId);
        return FoodEntryDtoMapper.toDto(requireEntry(mealLogId, entryId), objectMapper);
    }

    @Transactional(readOnly = true)
    public List<FoodEntryDto> listFoodEntries(User user, Long mealLogId) {
        requireOwnedMeal(user, mealLogId);
        return foodEntryRepository.findByMealLogIdOrderByIdAsc(mealLogId).stream()
                .map(entry -> FoodEntryDtoMapper.toDto(entry, objectMapper))
                .toList();
    }

    @Transactional
    public FoodEntryDto updateFoodEntry(User user, Long mealLogId, Long entryId, UpdateFoodEntryRequest request) {
        requireOwnedMeal(user, mealLogId);
        FoodEntry entry = requireEntry(mealLogId, entryId);
        NutritionCalculation calculation = nutritionCalculationService.recalculateFromSnapshot(entry, request.getQuantity(), request.getUnit());
        applyCalculation(entry, calculation);
        FoodEntry saved = foodEntryRepository.save(entry);
        mealLogRepository.findById(mealLogId).ifPresent(mealLogRepository::save);
        return FoodEntryDtoMapper.toDto(saved, objectMapper);
    }

    @Transactional
    public void deleteFoodEntry(User user, Long mealLogId, Long entryId) {
        MealLog mealLog = requireOwnedMeal(user, mealLogId);
        FoodEntry entry = requireEntry(mealLogId, entryId);
        mealLog.removeFoodEntry(entry);
        foodEntryRepository.delete(entry);
        mealLogRepository.save(mealLog);
    }

    FoodEntry requireOwnedEntry(User user, Long mealLogId, Long entryId) {
        requireOwnedMeal(user, mealLogId);
        return requireEntry(mealLogId, entryId);
    }

    @Transactional
    public FoodEntryDto addConvertedEntry(User user,
                                          MealLog mealLog,
                                          FoodItem foodItem,
                                          BigDecimal quantity,
                                          String unit,
                                          Long sourceMealItemId) {
        NutritionCalculation calculation = nutritionCalculationService.calculate(foodItem, quantity, unit);
        FoodEntry entry = new FoodEntry();
        entry.setMealLog(mealLog);
        entry.setFoodItem(foodItem);
        entry.setFoodNameSnapshot(foodItem.getName());
        entry.setNutritionBasis(calculation.nutritionBasis());
        entry.setNutritionSnapshot(calculation.nutritionSnapshotJson());
        entry.setSourceMealItemId(sourceMealItemId);
        applyCalculation(entry, calculation);
        FoodEntry saved = foodEntryRepository.save(entry);
        mealLog.addFoodEntry(saved);
        return FoodEntryDtoMapper.toDto(saved, objectMapper);
    }

    private void applyCalculation(FoodEntry entry, NutritionCalculation calculation) {
        entry.setQuantity(calculation.quantity());
        entry.setUnit(calculation.unit());
        entry.setOriginalQuantity(calculation.originalQuantity());
        entry.setOriginalUnit(calculation.originalUnit());
        entry.setCalories(calculation.nutrients().calories());
        entry.setProteinG(calculation.nutrients().proteinG());
        entry.setCarbohydratesG(calculation.nutrients().carbohydratesG());
        entry.setFatG(calculation.nutrients().fatG());
        entry.setFiberG(calculation.nutrients().fiberG());
        entry.setSugarG(calculation.nutrients().sugarG());
        entry.setSaturatedFatG(calculation.nutrients().saturatedFatG());
        entry.setSodiumMg(calculation.nutrients().sodiumMg());
    }

    private MealLog requireOwnedMeal(User user, Long mealLogId) {
        return mealLogRepository.findById(mealLogId)
                .map(mealLog -> {
                    if (!mealLog.getUser().getId().equals(user.getId())) throw new SecurityException("Unauthorized access to meal log");
                    return mealLog;
                })
                .orElseThrow(() -> new MealNotFoundException("Meal log not found: " + mealLogId));
    }

    private FoodEntry requireEntry(Long mealLogId, Long entryId) {
        return foodEntryRepository.findByIdAndMealLogId(entryId, mealLogId)
                .orElseThrow(() -> new FoodEntryNotFoundException("Food entry not found: " + entryId));
    }

    private FoodItem requireAccessibleFood(User user, Long foodId) {
        FoodItem food = foodItemRepository.findById(foodId)
                .orElseThrow(() -> new FoodNotFoundException("Food not found: " + foodId));
        if (food.getSourceType() == FoodSourceType.CUSTOM
                && (food.getOwnerUserId() == null || !food.getOwnerUserId().equals(user.getId()))) {
            throw new SecurityException("Unauthorized access to food");
        }
        return food;
    }
}
