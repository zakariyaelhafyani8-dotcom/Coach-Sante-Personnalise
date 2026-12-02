package com.gymtracker.food;

import com.gymtracker.ai.AiServiceClient;
import com.gymtracker.model.User;
import com.gymtracker.nutrition.FoodItem;
import com.gymtracker.nutrition.FoodItemRepository;
import com.gymtracker.nutrition.FoodSourceType;
import com.gymtracker.nutrition.NutritionBasis;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class FoodImportService {

    private final FoodItemRepository foodItemRepository;
    private final FoodCatalogService foodCatalogService;
    private final ExternalFoodSearchService externalFoodSearchService;
    private final AiServiceClient aiServiceClient;

    public FoodImportService(FoodItemRepository foodItemRepository,
                             FoodCatalogService foodCatalogService,
                             ExternalFoodSearchService externalFoodSearchService,
                             AiServiceClient aiServiceClient) {
        this.foodItemRepository = foodItemRepository;
        this.foodCatalogService = foodCatalogService;
        this.externalFoodSearchService = externalFoodSearchService;
        this.aiServiceClient = aiServiceClient;
    }

    @Transactional
    public FoodImportResult importExternal(User user, FoodImportRequest request) {
        String provider = request.getExternalProvider().trim();
        ExternalFoodProvider providerBean = externalFoodSearchService.provider(provider);
        String barcode = request.getBarcode() != null && !request.getBarcode().isBlank()
                ? request.getBarcode().trim()
                : request.getExternalId().trim();
        ExternalFoodDto external = providerBean.findByBarcode(barcode)
                .orElseThrow(() -> new FoodNotFoundException("External food not found: " + barcode));


        FoodItem candidate = toFoodItem(external);
        FoodItem duplicate = foodCatalogService.findDuplicate(candidate).orElse(null);
        if (duplicate != null) {
            return new FoodImportResult(FoodDtoMapper.toDto(duplicate), true, "Food already present in the internal catalog");
        }
        FoodItem saved;
        try {
            saved = foodItemRepository.save(candidate);
            foodItemRepository.flush();
        } catch (DataIntegrityViolationException ex) {
            throw new FoodConflictException("Food already exists in the internal catalog");
        }
        return new FoodImportResult(FoodDtoMapper.toDto(saved), false, "External food imported");
    }

    @Transactional
    @SuppressWarnings("unchecked")
    public MlFoodImportReport importMlCatalog(User admin, MlFoodImportRequest request) {
        int size = Math.max(1, request.getSize());
        int offset = request.getPage() * size;
        Map<String, Object> response = aiServiceClient.getNutritionFoods(size, offset);
        Object rawItems = response.get("items");
        List<Map<String, Object>> items = rawItems instanceof List<?> list
                ? list.stream().filter(Map.class::isInstance).map(item -> (Map<String, Object>) item).toList()
                : List.of();
        int total = intOr(response.get("total"), items.size());
        int imported = 0;
        int skippedExisting = 0;
        int invalid = 0;

        for (Map<String, Object> item : items) {
            String slug = string(item.get("slug"));
            String name = string(item.get("name"));
            if (slug == null || name == null) {
                invalid++;
                continue;
            }
            FoodItem candidate = new FoodItem();
            candidate.setSlug(uniqueSlug("ml-" + slugify(slug)));
            candidate.setName(name);
            candidate.setCategory(string(item.get("category")));
            candidate.setReferenceUnit("g");
            candidate.setNutritionBasis(NutritionBasis.UNKNOWN);
            candidate.setSourceType(FoodSourceType.EXTERNAL_IMPORTED);
            candidate.setExternalProvider("ML_CATALOG");
            candidate.setExternalId(slug);
            candidate.setExternalSourceUrl(null);
            candidate.setImportedAt(LocalDateTime.now());
            candidate.setServingLabel(string(item.get("serving_label")));
            candidate.setServingG(unknownNumber(item.get("serving_g")));
            applyKnownNutrition(candidate, item);

            FoodItem existing = foodItemRepository.findByExternalProviderAndExternalId("ML_CATALOG", slug).orElse(null);
            if (existing == null && candidate.getSlug() != null) {
                existing = foodItemRepository.findBySlug(candidate.getSlug()).orElse(null);
            }
            if (existing != null) {
                skippedExisting++;
                continue;
            }
            if (foodCatalogService.findDuplicate(candidate).isPresent()) {
                skippedExisting++;
                continue;
            }
            if (!request.isDryRun()) {
                foodItemRepository.save(candidate);
            }
            imported++;
        }

        int nextOffset = offset + items.size();
        return new MlFoodImportReport(total, imported, skippedExisting, invalid,
                items.size(), request.getPage(), size, nextOffset, request.isDryRun());
    }

    private FoodItem toFoodItem(ExternalFoodDto external) {
        FoodItem food = new FoodItem();
        food.setSlug(uniqueSlug(external.externalProvider() + "-" + slugify(external.externalId() != null ? external.externalId() : external.name())));
        food.setName(external.name());
        food.setDescription(external.description());
        food.setBrand(external.brand());
        food.setBarcode(external.barcode());
        food.setCategory(external.category());
        food.setReferenceUnit(external.referenceUnit() != null ? external.referenceUnit() : "g");
        food.setNutritionBasis(external.nutritionBasis() != null ? external.nutritionBasis() : NutritionBasis.UNKNOWN);
        FoodNutritionNormalizer.apply(food, external.nutrition());
        food.setServingLabel(external.servingLabel());
        food.setServingG(external.servingGrams());
        food.setSourceType(FoodSourceType.EXTERNAL_IMPORTED);
        food.setExternalProvider(external.externalProvider());
        food.setExternalId(external.externalId());
        food.setExternalSourceUrl(external.externalSourceUrl());
        food.setImportedAt(LocalDateTime.now());
        return food;
    }

    private void applyKnownNutrition(FoodItem food, Map<String, Object> item) {
        food.setKcal(unknownNumber(item.get("kcal")));
        food.setProteinG(unknownNumber(item.get("protein_g")));
        food.setCarbsG(unknownNumber(item.get("carbs_g")));
        food.setFatG(unknownNumber(item.get("fat_g")));
        food.setFiberG(unknownNumber(item.get("fiber_g")));
        food.setSugarG(unknownNumber(item.get("sugar_g")));
        food.setSatFatG(unknownNumber(item.get("sat_fat_g")));
        food.setSodiumMg(unknownNumber(item.get("sodium_mg")));
        food.setMagnesiumMg(unknownNumber(item.get("magnesium_mg")));
        food.setPotassiumMg(unknownNumber(item.get("potassium_mg")));
    }

    private Double unknownNumber(Object value) {
        if (value == null) return null;
        try {
            double parsed = value instanceof Number number ? number.doubleValue() : Double.parseDouble(String.valueOf(value));
            return Double.isFinite(parsed) && parsed >= 0 ? parsed : null;
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private int intOr(Object value, int defaultValue) {
        if (value == null) return defaultValue;
        try {
            return (int) Double.parseDouble(String.valueOf(value));
        } catch (NumberFormatException ex) {
            return defaultValue;
        }
    }

    private String string(Object value) {
        if (value == null) return null;
        String text = String.valueOf(value).trim();
        return text.isEmpty() ? null : text;
    }

    private String uniqueSlug(String base) {
        String slug = slugify(base);
        if (slug.isBlank()) slug = "food";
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
        return normalized;
    }
}
