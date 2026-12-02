package com.gymtracker;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gymtracker.foodtracking.FoodEntry;
import com.gymtracker.foodtracking.NutritionCalculation;
import com.gymtracker.foodtracking.NutritionCalculationException;
import com.gymtracker.foodtracking.NutritionCalculationService;
import com.gymtracker.nutrition.FoodItem;
import com.gymtracker.nutrition.FoodSourceType;
import com.gymtracker.nutrition.NutritionBasis;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class NutritionCalculationServiceTest {

    private final NutritionCalculationService service = new NutritionCalculationService(new ObjectMapper());

    @Test
    void chicken150gExample() {
        FoodItem chicken = food(NutritionBasis.PER_100_G, "g", 165.0, 31.0, 0.0, 3.6, null);
        NutritionCalculation result = service.calculate(chicken, new BigDecimal("150"), "g");

        assertEquals(new BigDecimal("247.500000"), result.nutrients().calories());
        assertEquals(new BigDecimal("46.500000"), result.nutrients().proteinG());
        assertEquals(BigDecimal.ZERO, result.nutrients().carbohydratesG());
        assertEquals(new BigDecimal("5.400000"), result.nutrients().fatG());
        assertEquals(new BigDecimal("150.000000").stripTrailingZeros(), result.quantity().stripTrailingZeros());
        assertEquals("g", result.unit());
        assertEquals(new BigDecimal("150").stripTrailingZeros(), result.originalQuantity().stripTrailingZeros());
    }

    @Test
    void kgConversionAndOriginalQuantity() {
        FoodItem chicken = food(NutritionBasis.PER_100_G, "g", 165.0, 31.0, 0.0, 3.6, null);
        NutritionCalculation result = service.calculate(chicken, new BigDecimal("0.15"), "kg");
        assertEquals(new BigDecimal("247.500000"), result.nutrients().calories());
        assertEquals(new BigDecimal("150.000000").stripTrailingZeros(), result.quantity().stripTrailingZeros());
        assertEquals("kg", result.originalUnit());
        assertEquals(new BigDecimal("0.15").stripTrailingZeros(), result.originalQuantity().stripTrailingZeros());
        assertEquals("g", result.unit());
    }

    @Test
    void per100MlUsesVolumeNotMass() {
        FoodItem drink = food(NutritionBasis.PER_100_ML, "ml", 50.0, 1.0, 10.0, 0.0, null);
        NutritionCalculation ml = service.calculate(drink, new BigDecimal("250"), "ml");
        NutritionCalculation litres = service.calculate(drink, new BigDecimal("0.25"), "l");
        NutritionCalculation centilitres = service.calculate(drink, new BigDecimal("25"), "cl");

        assertEquals(new BigDecimal("125.000000"), ml.nutrients().calories());
        assertEquals(ml.nutrients().calories(), litres.nutrients().calories());
        assertEquals(ml.nutrients().calories(), centilitres.nutrients().calories());
        assertEquals("ml", ml.unit());
        assertThrows(NutritionCalculationException.class, () -> service.calculate(drink, new BigDecimal("100"), "g"));
    }

    @Test
    void perServingUsesExplicitServingCountNotGrams() {
        FoodItem bar = food(NutritionBasis.PER_SERVING, "g", 200.0, 10.0, 20.0, 8.0, null);
        NutritionCalculation one = service.calculate(bar, BigDecimal.ONE, "serving");
        NutritionCalculation two = service.calculate(bar, new BigDecimal("2"), "portion");
        assertEquals(new BigDecimal("200.000000"), one.nutrients().calories());
        assertEquals(new BigDecimal("400.000000"), two.nutrients().calories());
        assertThrows(NutritionCalculationException.class, () -> service.calculate(bar, BigDecimal.ONE, "g"));
    }

    @Test
    void per100gServingRequiresKnownServingWeight() {
        FoodItem oats = food(NutritionBasis.PER_100_G, "g", 379.0, 13.5, 68.66, 5.89, 40.0);
        NutritionCalculation result = service.calculate(oats, BigDecimal.ONE, "serving");
        assertEquals(new BigDecimal("151.600000"), result.nutrients().calories());
        assertEquals(new BigDecimal("40.000000").stripTrailingZeros(), result.quantity().stripTrailingZeros());

        FoodItem noServing = food(NutritionBasis.PER_100_G, "g", 379.0, 13.5, 68.66, 5.89, null);
        assertThrows(NutritionCalculationException.class, () -> service.calculate(noServing, BigDecimal.ONE, "serving"));
    }

    @Test
    void per100MlServingRequiresKnownVolume() {
        FoodItem drink = food(NutritionBasis.PER_100_ML, "ml", 50.0, 1.0, 10.0, 0.0, 250.0);
        NutritionCalculation result = service.calculate(drink, BigDecimal.ONE, "serving");
        assertEquals(new BigDecimal("125.000000"), result.nutrients().calories());
        assertEquals(new BigDecimal("250.000000").stripTrailingZeros(), result.quantity().stripTrailingZeros());
    }

    @Test
    void unknownNutritionStaysUnknownNotZero() {
        FoodItem unknown = food(NutritionBasis.UNKNOWN, "g", null, null, null, null, null);
        NutritionCalculation result = service.calculate(unknown, new BigDecimal("100"), "g");
        assertNull(result.nutrients().calories());
        assertNull(result.nutrients().proteinG());
        assertNull(result.nutrients().carbohydratesG());
        assertNull(result.nutrients().fatG());
        assertEquals(NutritionBasis.UNKNOWN, result.nutritionBasis());
    }

    @Test
    void knownZeroIsNotUnknown() {
        FoodItem noCarbs = food(NutritionBasis.PER_100_G, "g", 165.0, 31.0, 0.0, 3.6, null);
        NutritionCalculation result = service.calculate(noCarbs, new BigDecimal("100"), "g");
        assertEquals(BigDecimal.ZERO, result.nutrients().carbohydratesG());
    }

    @Test
    void partialNutritionKeepsUnknownFieldsNull() {
        FoodItem partial = food(NutritionBasis.PER_100_G, "g", 100.0, null, 10.0, null, null);
        NutritionCalculation result = service.calculate(partial, new BigDecimal("100"), "g");
        assertEquals(new BigDecimal("100.000000"), result.nutrients().calories());
        assertNull(result.nutrients().proteinG());
        assertEquals(new BigDecimal("10.000000"), result.nutrients().carbohydratesG());
        assertNull(result.nutrients().fatG());
    }

    @Test
    void invalidQuantityUnitAndIncompatibleBasisAreRejected() {
        FoodItem food = food(NutritionBasis.PER_100_G, "g", 100.0, 1.0, 1.0, 1.0, null);
        assertThrows(NutritionCalculationException.class, () -> service.calculate(food, null, "g"));
        assertThrows(NutritionCalculationException.class, () -> service.calculate(food, BigDecimal.ZERO, "g"));
        assertThrows(NutritionCalculationException.class, () -> service.calculate(food, new BigDecimal("-1"), "g"));
        assertThrows(NutritionCalculationException.class, () -> service.calculate(food, new BigDecimal("1000000000000"), "g"));
        assertThrows(NutritionCalculationException.class, () -> service.calculate(food, BigDecimal.ONE, "cup"));
        assertThrows(NutritionCalculationException.class, () -> service.calculate(food, BigDecimal.ONE, ""));
        assertThrows(NutritionCalculationException.class, () -> service.calculate(food, BigDecimal.ONE, "ml"));
    }

    @Test
    void recalculateUpdatesOnlyFromOriginalSnapshot() {
        FoodItem food = food(NutritionBasis.PER_100_G, "g", 165.0, 31.0, 0.0, 3.6, null);
        NutritionCalculation first = service.calculate(food, new BigDecimal("150"), "g");

        FoodEntry entry = new FoodEntry();
        entry.setNutritionBasis(first.nutritionBasis());
        entry.setNutritionSnapshot(first.nutritionSnapshotJson());
        food.setKcal(999.0);

        NutritionCalculation updated = service.recalculateFromSnapshot(entry, new BigDecimal("300"), "g");
        assertEquals(new BigDecimal("495.000000"), updated.nutrients().calories());
        assertEquals(new BigDecimal("93.000000"), updated.nutrients().proteinG());
        assertEquals(new BigDecimal("10.800000"), updated.nutrients().fatG());
        assertEquals(first.nutritionSnapshotJson(), updated.nutritionSnapshotJson());
    }

    private FoodItem food(NutritionBasis basis, String referenceUnit,
                          Double kcal, Double protein, Double carbs, Double fat, Double serving) {
        FoodItem food = new FoodItem();
        food.setSlug("test-food");
        food.setName("Test food");
        food.setSourceType(FoodSourceType.INTERNAL);
        food.setNutritionBasis(basis);
        food.setReferenceUnit(referenceUnit);
        food.setKcal(kcal);
        food.setProteinG(protein);
        food.setCarbsG(carbs);
        food.setFatG(fat);
        food.setServingG(serving);
        return food;
    }
}
