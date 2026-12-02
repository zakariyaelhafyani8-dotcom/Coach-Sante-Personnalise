package com.gymtracker.healthdashboard;

import com.gymtracker.foodtracking.NutritionCalculationException;
import com.gymtracker.foodtracking.NutritionHistoryPeriod;
import com.gymtracker.foodtracking.NutritionTrackingService;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.*;

class HealthPeriodResolverTest {

    private final HealthPeriodResolver resolver = new HealthPeriodResolver(new NutritionTrackingService(null, null, null));

    @Test
    void todaySevenThirtyAndNinetyAreInclusive() {
        assertEquals(1, resolver.resolve(null, LocalDate.of(2026, 12, 1), NutritionHistoryPeriod.TODAY, "Europe/Paris", null).days());
        assertEquals(7, resolver.resolve(null, LocalDate.of(2026, 12, 7), NutritionHistoryPeriod.LAST_7_DAYS, "Europe/Paris", null).days());
        assertEquals(30, resolver.resolve(null, LocalDate.of(2026, 12, 30), NutritionHistoryPeriod.LAST_30_DAYS, "Europe/Paris", null).days());
        assertEquals(90, resolver.resolve(null, LocalDate.of(2026, 12, 31), NutritionHistoryPeriod.LAST_90_DAYS, "Europe/Paris", null).days());
    }

    @Test
    void customUsesInclusiveBoundsAndTimezone() {
        HealthPeriodResolver.HealthPeriod period = resolver.resolve(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 3), NutritionHistoryPeriod.CUSTOM, "America/New_York", null);
        assertEquals(3, period.days());
        assertEquals(ZoneId.of("America/New_York"), period.zone());
    }

    @Test
    void rejectsReverseRangeTooLargeAndInvalidTimezone() {
        assertThrows(NutritionCalculationException.class, () -> resolver.resolve(LocalDate.of(2026, 12, 2), LocalDate.of(2026, 12, 1), null, "UTC", null));
        assertThrows(NutritionCalculationException.class, () -> resolver.resolve(LocalDate.of(2025, 1, 1), LocalDate.of(2026, 12, 2), null, "UTC", null));
        assertThrows(NutritionCalculationException.class, () -> resolver.resolve(null, null, null, "not-a-zone", null));
    }
}
