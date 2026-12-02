package com.gymtracker.foodtracking;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gymtracker.nutrition.FoodItem;
import com.gymtracker.nutrition.FoodSourceType;
import com.gymtracker.nutrition.NutritionBasis;
import com.gymtracker.nutrition.ReferenceUnit;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.util.Locale;

@Service
public class NutritionCalculationService {

    public static final int ROUNDING_SCALE = 6;
    public static final RoundingMode ROUNDING_MODE = RoundingMode.HALF_UP;
    public static final MathContext MATH_CONTEXT = new MathContext(38, ROUNDING_MODE);
    public static final BigDecimal MAX_QUANTITY = new BigDecimal("999999999.999999");

    private final ObjectMapper objectMapper;

    public NutritionCalculationService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public NutritionCalculation calculate(FoodItem food, BigDecimal quantity, String unit) {
        if (food == null) throw new NutritionCalculationException("Food is required");
        if (food.getName() == null || food.getName().isBlank()) throw new NutritionCalculationException("Food name is required");
        BigDecimal normalizedQuantity = validateQuantity(quantity);
        ConsumptionUnit consumptionUnit = ConsumptionUnit.parse(unit);
        String originalUnit = consumptionUnit.dbValue();
        NutritionBasis basis = food.getNutritionBasis() != null ? food.getNutritionBasis() : NutritionBasis.UNKNOWN;
        String referenceUnit = ReferenceUnit.parse(food.getReferenceUnit()).getDbValue();

        NutrientSet perReference = NutrientSet.empty();
        if (basis != NutritionBasis.UNKNOWN) {
            perReference = new NutrientSet(
                    decimal(food.getKcal()),
                    decimal(food.getProteinG()),
                    decimal(food.getCarbsG()),
                    decimal(food.getFatG()),
                    decimal(food.getFiberG()),
                    decimal(food.getSugarG()),
                    decimal(food.getSatFatG()),
                    decimal(food.getSodiumMg())
            );
        }

        Conversion conversion = convertQuantity(normalizedQuantity, consumptionUnit, basis, referenceUnit, decimal(food.getServingG()));
        NutrientSet calculated = basis == NutritionBasis.UNKNOWN ? NutrientSet.empty() : perReference.multiply(conversion.factor());
        FoodNutritionSnapshot snapshot = new FoodNutritionSnapshot(
                food.getId(),
                food.getSlug(),
                food.getName(),
                food.getBrand(),
                food.getCategory(),
                basis,
                referenceUnit,
                decimal(food.getServingG()),
                perReference,
                food.getSourceType() != null ? food.getSourceType().name() : FoodSourceType.INTERNAL.name(),
                food.getExternalProvider(),
                food.getExternalId(),
                food.getExternalSourceUrl(),
                null
        );
        return new NutritionCalculation(
                calculated,
                conversion.quantity(),
                conversion.unit(),
                normalizedQuantity,
                originalUnit,
                basis,
                writeJson(snapshot)
        );
    }

    public NutritionCalculation recalculateFromSnapshot(FoodEntry current, BigDecimal quantity, String unit) {
        BigDecimal normalizedQuantity = validateQuantity(quantity);
        ConsumptionUnit consumptionUnit = ConsumptionUnit.parse(unit);
        FoodNutritionSnapshot snapshot = readSnapshot(current.getNutritionSnapshot());
        NutritionBasis basis = snapshot.nutritionBasis() != null ? snapshot.nutritionBasis() : current.getNutritionBasis();
        String referenceUnit = snapshot.referenceUnit() != null ? snapshot.referenceUnit() : "g";
        BigDecimal servingAmount = snapshot.servingAmount();
        Conversion conversion = convertQuantity(normalizedQuantity, consumptionUnit, basis, referenceUnit, servingAmount);
        NutrientSet calculated = basis == NutritionBasis.UNKNOWN
                ? NutrientSet.empty()
                : snapshot.nutrientsPerReference().multiply(conversion.factor());
        return new NutritionCalculation(
                calculated,
                conversion.quantity(),
                conversion.unit(),
                normalizedQuantity,
                consumptionUnit.dbValue(),
                basis,
                current.getNutritionSnapshot()
        );
    }

    public FoodNutritionSnapshot readSnapshot(String json) {
        try {
            FoodNutritionSnapshot snapshot = objectMapper.readValue(json, FoodNutritionSnapshot.class);
            if (snapshot.nutrientsPerReference() == null) throw new NutritionCalculationException("Nutrition snapshot is invalid");
            return snapshot;
        } catch (JsonProcessingException ex) {
            throw new NutritionCalculationException("Nutrition snapshot is invalid");
        }
    }

    public String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException ex) {
            throw new NutritionCalculationException("Could not create nutrition snapshot");
        }
    }

    public BigDecimal validateQuantity(BigDecimal quantity) {
        if (quantity == null) throw new NutritionCalculationException("Quantity is required");
        if (quantity.compareTo(BigDecimal.ZERO) <= 0) throw new NutritionCalculationException("Quantity must be greater than zero");
        if (quantity.compareTo(MAX_QUANTITY) > 0) throw new NutritionCalculationException("Quantity is too high");
        return quantity.stripTrailingZeros();
    }

    private Conversion convertQuantity(BigDecimal quantity,
                                       ConsumptionUnit unit,
                                       NutritionBasis basis,
                                       String referenceUnit,
                                       BigDecimal servingAmount) {
        if (basis == NutritionBasis.UNKNOWN) {
            return new Conversion(quantity, unit.dbValue(), BigDecimal.ONE);
        }
        if (basis == NutritionBasis.PER_SERVING) {
            if (unit != ConsumptionUnit.SERVING) throw new NutritionCalculationException("PER_SERVING requires unit=serving");
            return new Conversion(quantity, ConsumptionUnit.SERVING.dbValue(), quantity);
        }
        if (basis == NutritionBasis.PER_100_G) {
            if (!"g".equals(referenceUnit)) throw new NutritionCalculationException("PER_100_G requires referenceUnit=g");
            if (!unit.isMass()) {
                if (unit == ConsumptionUnit.SERVING) {
                    BigDecimal gramsPerServing = positiveServing(servingAmount, "g");
                    return new Conversion(quantity.multiply(gramsPerServing, MATH_CONTEXT), "g", quantity.multiply(gramsPerServing, MATH_CONTEXT).divide(BigDecimal.valueOf(100), MATH_CONTEXT));
                }
                throw new NutritionCalculationException("Incompatible unit for PER_100_G: " + unit.dbValue());
            }
            BigDecimal grams = unit.toMassGrams(quantity);
            return new Conversion(grams, "g", grams.divide(BigDecimal.valueOf(100), MATH_CONTEXT));
        }
        if (basis == NutritionBasis.PER_100_ML) {
            if (!"ml".equals(referenceUnit)) throw new NutritionCalculationException("PER_100_ML requires referenceUnit=ml");
            if (!unit.isVolume()) {
                if (unit == ConsumptionUnit.SERVING) {
                    BigDecimal mlPerServing = positiveServing(servingAmount, "ml");
                    return new Conversion(quantity.multiply(mlPerServing, MATH_CONTEXT), "ml", quantity.multiply(mlPerServing, MATH_CONTEXT).divide(BigDecimal.valueOf(100), MATH_CONTEXT));
                }
                throw new NutritionCalculationException("Incompatible unit for PER_100_ML: " + unit.dbValue());
            }
            BigDecimal ml = unit.toVolumeMl(quantity);
            return new Conversion(ml, "ml", ml.divide(BigDecimal.valueOf(100), MATH_CONTEXT));
        }
        throw new NutritionCalculationException("Unsupported nutrition basis: " + basis);
    }

    private BigDecimal positiveServing(BigDecimal value, String unit) {
        if (value == null || value.compareTo(BigDecimal.ZERO) <= 0) throw new NutritionCalculationException("Serving size is required for unit=serving");
        return value;
    }

    private BigDecimal decimal(Double value) {
        if (value == null || !Double.isFinite(value) || value < 0) return null;
        return BigDecimal.valueOf(value);
    }

    private record Conversion(BigDecimal quantity, String unit, BigDecimal factor) {}

    public enum ConsumptionUnit {
        G("g"),
        KG("kg"),
        ML("ml"),
        L("l"),
        CL("cl"),
        SERVING("serving");

        private final String dbValue;

        ConsumptionUnit(String dbValue) { this.dbValue = dbValue; }

        public String dbValue() { return dbValue; }
        public boolean isMass() { return this == G || this == KG; }
        public boolean isVolume() { return this == ML || this == L || this == CL; }

        public BigDecimal toMassGrams(BigDecimal quantity) {
            return switch (this) {
                case G -> quantity;
                case KG -> quantity.multiply(BigDecimal.valueOf(1000), MATH_CONTEXT);
                default -> throw new NutritionCalculationException("Incompatible unit: " + dbValue);
            };
        }

        public BigDecimal toVolumeMl(BigDecimal quantity) {
            return switch (this) {
                case ML -> quantity;
                case L -> quantity.multiply(BigDecimal.valueOf(1000), MATH_CONTEXT);
                case CL -> quantity.multiply(BigDecimal.TEN, MATH_CONTEXT);
                default -> throw new NutritionCalculationException("Incompatible unit: " + dbValue);
            };
        }

        public static ConsumptionUnit parse(String value) {
            if (value == null || value.isBlank()) throw new NutritionCalculationException("Unit is required");
            String normalized = value.trim().toLowerCase(Locale.ROOT);
            return switch (normalized) {
                case "g", "gram", "grams" -> G;
                case "kg", "kilogram", "kilograms" -> KG;
                case "ml", "milliliter", "millilitre", "milliliters", "millilitres" -> ML;
                case "l", "liter", "litre", "liters", "litres" -> L;
                case "cl" -> CL;
                case "serving", "portion", "servings", "portions" -> SERVING;
                default -> throw new NutritionCalculationException("Invalid unit: " + value);
            };
        }
    }
}
