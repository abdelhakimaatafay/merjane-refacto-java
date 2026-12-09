package com.nimbleways.springboilerplate.entities;

import com.nimbleways.springboilerplate.utils.Annotations.UnitTest;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static com.nimbleways.springboilerplate.utils.ProductFixtures.expirable;
import static com.nimbleways.springboilerplate.utils.ProductFixtures.normal;
import static com.nimbleways.springboilerplate.utils.ProductFixtures.seasonal;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@UnitTest
class ProductTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 6, 15);

    @Test
    void isAvailableOnlyWhenStockIsPositive() {
        assertTrue(normal("Cable", 1, 0).isAvailable());
        assertFalse(normal("Cable", 0, 0).isAvailable());
    }

    @Test
    void decrementAvailabilityRemovesOneUnit() {
        Product product = normal("Cable", 3, 0);

        product.decrementAvailability();

        assertEquals(2, product.getAvailable());
    }

    @Test
    void clearAvailabilityEmptiesStock() {
        Product product = normal("Cable", 3, 0);

        product.clearAvailability();

        assertEquals(0, product.getAvailable());
    }

    @Test
    void hasLeadTimeOnlyWhenLeadTimeIsPositive() {
        assertTrue(normal("Cable", 0, 1).hasLeadTime());
        assertFalse(normal("Cable", 0, 0).hasLeadTime());
    }

    @Test
    void isExpiredOnceExpiryDateIsReached() {
        assertFalse(expirable("Milk", 1, 0, TODAY.plusDays(1)).isExpiredOn(TODAY));
        assertTrue(expirable("Milk", 1, 0, TODAY).isExpiredOn(TODAY));
        assertTrue(expirable("Milk", 1, 0, TODAY.minusDays(1)).isExpiredOn(TODAY));
    }

    @Test
    void isInSeasonStrictlyBetweenSeasonBounds() {
        assertTrue(seasonal("Melon", 1, 0, TODAY.minusDays(1), TODAY.plusDays(1)).isInSeasonOn(TODAY));
        assertFalse(seasonal("Melon", 1, 0, TODAY, TODAY.plusDays(1)).isInSeasonOn(TODAY));
        assertFalse(seasonal("Melon", 1, 0, TODAY.minusDays(1), TODAY).isInSeasonOn(TODAY));
    }

    @Test
    void seasonHasNotStartedWhenStartIsInTheFuture() {
        assertTrue(seasonal("Melon", 1, 0, TODAY.plusDays(1), TODAY.plusDays(9)).isSeasonNotStartedOn(TODAY));
        assertFalse(seasonal("Melon", 1, 0, TODAY, TODAY.plusDays(9)).isSeasonNotStartedOn(TODAY));
    }

    @Test
    void restockEndsAfterSeasonWhenLeadTimeExceedsRemainingSeason() {
        Product product = seasonal("Melon", 0, 10, TODAY.minusDays(1), TODAY.plusDays(9));

        assertTrue(product.isRestockedAfterSeasonEnd(TODAY));
        assertFalse(product.isRestockedAfterSeasonEnd(TODAY.minusDays(1)));
    }
}
