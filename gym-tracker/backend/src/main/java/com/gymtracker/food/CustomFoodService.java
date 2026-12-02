package com.gymtracker.food;

import com.gymtracker.model.User;
import com.gymtracker.nutrition.FoodItem;
import com.gymtracker.nutrition.FoodItemRepository;
import com.gymtracker.nutrition.FoodSourceType;
import com.gymtracker.nutrition.NutritionBasis;
import com.gymtracker.nutrition.ReferenceUnit;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Service
public class CustomFoodService {

    private final FoodItemRepository foodItemRepository;

    public CustomFoodService(FoodItemRepository foodItemRepository) {
        this.foodItemRepository = foodItemRepository;
    }

    @Transactional(readOnly = true)
    public java.util.List<FoodDto> list(User user) {
        return foodItemRepository.findCustomByOwnerUserId(user.getId()).stream()
                .map(FoodDtoMapper::toDto)
                .toList();
    }

    @Transactional
    public FoodDto create(User user, CustomFoodRequest request) {
        validateNutritionBasis(request);
        String name = request.getName().trim();
        Optional<FoodItem> duplicate = foodItemRepository.findCustomByOwnerAndNameIgnoreCase(user.getId(), name);
        if (duplicate.isPresent()) {
            throw new FoodConflictException("You already have a custom food named " + name);
        }
        String barcode = trimOrNull(request.getBarcode());
        if (barcode != null && foodItemRepository.findByBarcode(barcode).isPresent()) {
            throw new FoodConflictException("A food with barcode " + barcode + " already exists");
        }
        FoodItem food = new FoodItem();
        food.setSlug(uniqueCustomSlug(user.getId(), name));
        applyRequest(food, request);
        food.setSourceType(FoodSourceType.CUSTOM);
        food.setOwnerUserId(user.getId());
        food.setCreatedAt(LocalDateTime.now());
        try {
            FoodItem saved = foodItemRepository.save(food);
            foodItemRepository.flush();
            return FoodDtoMapper.toDto(saved);
        } catch (DataIntegrityViolationException ex) {
            throw new FoodConflictException("Custom food conflicts with an existing catalog entry");
        }
    }

    @Transactional
    public FoodDto update(User user, Long id, CustomFoodRequest request) {
        validateNutritionBasis(request);
        FoodItem food = requireOwnCustom(user, id);
        String newName = request.getName().trim();
        if (!food.getName().equalsIgnoreCase(newName)) {
            foodItemRepository.findCustomByOwnerAndNameIgnoreCase(user.getId(), newName)
                    .filter(existing -> !existing.getId().equals(food.getId()))
                    .ifPresent(existing -> {
                        throw new FoodConflictException("You already have a custom food named " + newName);
                    });
        }
        String barcode = trimOrNull(request.getBarcode());
        if (barcode != null && !barcode.equals(food.getBarcode())
                && foodItemRepository.findByBarcode(barcode).filter(existing -> !existing.getId().equals(food.getId())).isPresent()) {
            throw new FoodConflictException("A food with barcode " + barcode + " already exists");
        }
        applyRequest(food, request);
        food.setSourceType(FoodSourceType.CUSTOM);
        food.setOwnerUserId(user.getId());
        try {
            FoodItem saved = foodItemRepository.save(food);
            foodItemRepository.flush();
            return FoodDtoMapper.toDto(saved);
        } catch (DataIntegrityViolationException ex) {
            throw new FoodConflictException("Custom food conflicts with an existing catalog entry");
        }
    }

    @Transactional
    public void delete(User user, Long id) {
        FoodItem food = requireOwnCustom(user, id);
        foodItemRepository.delete(food);
    }

    FoodItem requireOwnCustom(User user, Long id) {
        FoodItem food = foodItemRepository.findById(id)
                .orElseThrow(() -> new FoodNotFoundException("Custom food not found: " + id));
        if (food.getSourceType() != FoodSourceType.CUSTOM
                || food.getOwnerUserId() == null
                || !food.getOwnerUserId().equals(user.getId())) {
            throw new SecurityException("Unauthorized access to custom food");
        }
        return food;
    }

    private void applyRequest(FoodItem food, CustomFoodRequest request) {
        food.setName(request.getName().trim());
        food.setDescription(trimOrNull(request.getDescription()));
        food.setBrand(trimOrNull(request.getBrand()));
        food.setBarcode(trimOrNull(request.getBarcode()));
        food.setCategory(trimOrNull(request.getCategory()));
        food.setReferenceUnit(ReferenceUnit.parse(request.getReferenceUnit()).getDbValue());
        food.setNutritionBasis(request.getNutritionBasis() != null ? request.getNutritionBasis() : NutritionBasis.UNKNOWN);
        food.setKcal(FoodNutritionNormalizer.sanitizeNonNegative(request.getCalories()));
        food.setProteinG(FoodNutritionNormalizer.sanitizeNonNegative(request.getProteinG()));
        food.setCarbsG(FoodNutritionNormalizer.sanitizeNonNegative(request.getCarbohydratesG()));
        food.setFatG(FoodNutritionNormalizer.sanitizeNonNegative(request.getFatG()));
        food.setFiberG(FoodNutritionNormalizer.sanitizeNonNegative(request.getFiberG()));
        food.setSugarG(FoodNutritionNormalizer.sanitizeNonNegative(request.getSugarG()));
        food.setSatFatG(FoodNutritionNormalizer.sanitizeNonNegative(request.getSaturatedFatG()));
        food.setSodiumMg(FoodNutritionNormalizer.sanitizeNonNegative(request.getSodiumMg()));
        food.setMagnesiumMg(FoodNutritionNormalizer.sanitizeNonNegative(request.getMagnesiumMg()));
        food.setPotassiumMg(FoodNutritionNormalizer.sanitizeNonNegative(request.getPotassiumMg()));
        food.setServingLabel(trimOrNull(request.getServingLabel()));
        food.setServingG(FoodNutritionNormalizer.sanitizeNonNegative(request.getServingAmount()));
    }

    private void validateNutritionBasis(CustomFoodRequest request) {
        if (request.getNutritionBasis() == null) {
            throw new IllegalArgumentException("Nutrition basis is required");
        }
        validateNutritionBasisUnits(request.getNutritionBasis(), ReferenceUnit.parse(request.getReferenceUnit()));
    }

    private void validateNutritionBasisUnits(NutritionBasis basis, ReferenceUnit referenceUnit) {
        if (basis == NutritionBasis.PER_100_G && referenceUnit != ReferenceUnit.G) {
            throw new IllegalArgumentException("PER_100_G requires referenceUnit=g");
        }
        if (basis == NutritionBasis.PER_100_ML && referenceUnit != ReferenceUnit.ML) {
            throw new IllegalArgumentException("PER_100_ML requires referenceUnit=ml");
        }
    }

    private String uniqueCustomSlug(Long userId, String name) {
        String base = slugify(name);
        String slug = "custom-" + userId + "-" + base;
        if (slug.length() > 220) {
            slug = slug.substring(0, 220);
        }
        String candidate = slug;
        int suffix = 2;
        while (foodItemRepository.findBySlug(candidate).isPresent()) {
            candidate = slug + "-" + suffix++;
        }
        return candidate;
    }

    private String slugify(String value) {
        String normalized = Normalizer.normalize(value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}+", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-|-$", "");
        return normalized.isBlank() ? UUID.randomUUID().toString() : normalized;
    }

    private String trimOrNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
