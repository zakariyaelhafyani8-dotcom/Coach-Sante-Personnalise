package com.gymtracker;

import com.gymtracker.food.ExternalFoodDto;
import com.gymtracker.food.ExternalFoodProvider;
import com.gymtracker.food.ExternalFoodSearchService;
import com.gymtracker.food.FoodCatalogService;
import com.gymtracker.food.FoodImportService;
import com.gymtracker.food.FoodImportRequest;
import com.gymtracker.food.FoodImportResult;
import com.gymtracker.food.FoodNutrition;
import com.gymtracker.food.MlFoodImportReport;
import com.gymtracker.food.MlFoodImportRequest;
import com.gymtracker.ai.AiServiceClient;
import com.gymtracker.model.User;
import com.gymtracker.nutrition.FoodItem;
import com.gymtracker.nutrition.FoodItemRepository;
import com.gymtracker.nutrition.FoodSourceType;
import com.gymtracker.nutrition.NutritionBasis;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FoodImportServiceTest {

    @Mock
    private FoodItemRepository foodItemRepository;
    @Mock
    private FoodCatalogService foodCatalogService;
    @Mock
    private ExternalFoodSearchService externalFoodSearchService;
    @Mock
    private ExternalFoodProvider provider;
    @Mock
    private AiServiceClient aiServiceClient;

    private FoodImportService service;
    private User user;

    @BeforeEach
    void setUp() {
        service = new FoodImportService(foodItemRepository, foodCatalogService, externalFoodSearchService, aiServiceClient);
        user = new User("food@test.com", "secret123", "Food");
        user.setId(42L);
    }

    @Test
    void explicitExternalImportPersistsLocalCopyWithProvenanceAndSnapshotSource() {
        ExternalFoodDto external = external();
        when(externalFoodSearchService.provider("OPEN_FOOD_FACTS")).thenReturn(provider);
        when(provider.findByBarcode("3017620422003")).thenReturn(Optional.of(external));
        when(foodCatalogService.findDuplicate(any())).thenReturn(Optional.empty());
        when(foodItemRepository.save(any(FoodItem.class))).thenAnswer(invocation -> {
            FoodItem item = invocation.getArgument(0);
            item.setId(100L);
            return item;
        });

        FoodImportRequest request = new FoodImportRequest();
        request.setExternalProvider("OPEN_FOOD_FACTS");
        request.setExternalId("3017620422003");

        FoodImportResult result = service.importExternal(user, request);

        assertFalse(result.duplicate());
        assertEquals("OPEN_FOOD_FACTS", result.food().externalProvider());
        assertEquals("3017620422003", result.food().externalId());
        assertEquals(FoodSourceType.EXTERNAL_IMPORTED, result.food().sourceType());
        assertEquals(539.0, result.food().caloriesPer100g());
        verify(foodItemRepository).save(argThat(item -> item.getOwnerUserId() == null
                && item.getSourceType() == FoodSourceType.EXTERNAL_IMPORTED
                && item.getNutritionBasis() == NutritionBasis.PER_100_G));
    }

    @Test
    void duplicateExternalFoodReturnsExistingWithoutSecondInsert() {
        FoodItem existing = new FoodItem();
        existing.setId(9L);
        existing.setName("Nutella");
        existing.setSourceType(FoodSourceType.EXTERNAL_IMPORTED);
        when(externalFoodSearchService.provider("OPEN_FOOD_FACTS")).thenReturn(provider);
        when(provider.findByBarcode("3017620422003")).thenReturn(Optional.of(external()));
        when(foodCatalogService.findDuplicate(any())).thenReturn(Optional.of(existing));

        FoodImportRequest request = new FoodImportRequest();
        request.setExternalProvider("OPEN_FOOD_FACTS");
        request.setExternalId("3017620422003");

        FoodImportResult result = service.importExternal(user, request);

        assertTrue(result.duplicate());
        assertEquals(9L, result.food().id());
        verify(foodItemRepository, never()).save(any());
    }

    @Test
    void mlCatalogDryRunDoesNotInventNutritionBasisOrSave() {
        MlFoodImportRequest request = new MlFoodImportRequest();
        request.setDryRun(true);
        request.setSize(10);
        when(aiServiceClient.getNutritionFoods(10, 0)).thenReturn(Map.of(
                "total", 1,
                "items", List.of(Map.of(
                        "slug", "oats",
                        "name", "Rolled oats",
                        "category", "grain",
                        "kcal", 379,
                        "protein_g", 13.5,
                        "carbs_g", 68.66,
                        "fat_g", 5.89,
                        "serving_g", 40
                ))
        ));
        when(foodItemRepository.findByExternalProviderAndExternalId("ML_CATALOG", "oats")).thenReturn(Optional.empty());
        when(foodItemRepository.findBySlug(anyString())).thenReturn(Optional.empty());
        when(foodCatalogService.findDuplicate(any())).thenReturn(Optional.empty());

        MlFoodImportReport report = service.importMlCatalog(user, request);

        assertTrue(report.dryRun());
        assertEquals(1, report.totalCandidates());
        assertEquals(1, report.imported());
        assertEquals(1, report.unknownNutritionBasis());
        verify(foodItemRepository, never()).save(any());
        verify(aiServiceClient).getNutritionFoods(10, 0);
    }

    private ExternalFoodDto external() {
        return new ExternalFoodDto(
                "OPEN_FOOD_FACTS",
                "3017620422003",
                "Nutella",
                null,
                "Ferrero",
                "3017620422003",
                "Spreads",
                NutritionBasis.PER_100_G,
                "g",
                new FoodNutrition(539.0, 6.3, 57.5, 30.9, null, 56.3, 10.6, 42.8, null, null),
                null,
                null,
                "https://world.openfoodfacts.org/product/3017620422003",
                List.of("fiber"),
                false
        );
    }
}
