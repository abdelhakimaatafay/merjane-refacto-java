package com.nimbleways.springboilerplate.services.implementations.product;

import com.nimbleways.springboilerplate.entities.Product;
import com.nimbleways.springboilerplate.entities.ProductType;
import com.nimbleways.springboilerplate.services.implementations.NotificationService;
import com.nimbleways.springboilerplate.utils.Annotations.UnitTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneOffset;

import static com.nimbleways.springboilerplate.utils.ProductFixtures.seasonal;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;

@UnitTest
@ExtendWith(MockitoExtension.class)
class SeasonalProductOrderHandlerTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 6, 15);

    @Mock
    private NotificationService notificationService;

    private SeasonalProductOrderHandler handler;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(TODAY.atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
        handler = new SeasonalProductOrderHandler(notificationService, clock);
    }

    @Test
    void supportsSeasonalProducts() {
        assertEquals(ProductType.SEASONAL, handler.supportedType());
    }

    @Test
    void inSeasonAndInStockProductIsSold() {
        Product product = seasonal("Watermelon", 30, 15, TODAY.minusDays(2), TODAY.plusDays(58));

        handler.handle(product);

        assertEquals(29, product.getAvailable());
        verifyNoInteractions(notificationService);
    }

    @Test
    void inSeasonOutOfStockProductRestockedBeforeSeasonEndTriggersDelayNotification() {
        Product product = seasonal("Watermelon", 0, 15, TODAY.minusDays(2), TODAY.plusDays(58));

        handler.handle(product);

        assertEquals(0, product.getAvailable());
        verify(notificationService).sendDelayNotification(15, "Watermelon");
        verifyNoMoreInteractions(notificationService);
    }

    @Test
    void inSeasonOutOfStockProductRestockedAfterSeasonEndIsUnavailable() {
        Product product = seasonal("Peach", 0, 30, TODAY.minusDays(2), TODAY.plusDays(10));

        handler.handle(product);

        assertEquals(0, product.getAvailable());
        verify(notificationService).sendOutOfStockNotification("Peach");
        verifyNoMoreInteractions(notificationService);
    }

    @Test
    void productBeforeSeasonIsUnavailableButKeepsItsStock() {
        Product product = seasonal("Grapes", 30, 15, TODAY.plusDays(180), TODAY.plusDays(240));

        handler.handle(product);

        assertEquals(30, product.getAvailable());
        verify(notificationService).sendOutOfStockNotification("Grapes");
        verifyNoMoreInteractions(notificationService);
    }

    @Test
    void productBeforeSeasonRestockedAfterSeasonEndIsUnavailableAndEmptied() {
        Product product = seasonal("Grapes", 30, 90, TODAY.plusDays(10), TODAY.plusDays(20));

        handler.handle(product);

        assertEquals(0, product.getAvailable());
        verify(notificationService).sendOutOfStockNotification("Grapes");
        verifyNoMoreInteractions(notificationService);
    }

    @Test
    void productAfterSeasonIsUnavailableAndEmptied() {
        Product product = seasonal("Cherry", 30, 15, TODAY.minusDays(90), TODAY.minusDays(10));

        handler.handle(product);

        assertEquals(0, product.getAvailable());
        verify(notificationService).sendOutOfStockNotification("Cherry");
        verifyNoMoreInteractions(notificationService);
    }
}
