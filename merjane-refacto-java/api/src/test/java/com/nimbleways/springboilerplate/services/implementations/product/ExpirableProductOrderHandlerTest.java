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

import static com.nimbleways.springboilerplate.utils.ProductFixtures.expirable;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@UnitTest
@ExtendWith(MockitoExtension.class)
class ExpirableProductOrderHandlerTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 6, 15);

    @Mock
    private NotificationService notificationService;

    private ExpirableProductOrderHandler handler;

    @BeforeEach
    void setUp() {
        Clock clock = Clock.fixed(TODAY.atStartOfDay().toInstant(ZoneOffset.UTC), ZoneOffset.UTC);
        handler = new ExpirableProductOrderHandler(notificationService, clock);
    }

    @Test
    void supportsExpirableProducts() {
        assertEquals(ProductType.EXPIRABLE, handler.supportedType());
    }

    @Test
    void notExpiredAndInStockProductIsSold() {
        Product product = expirable("Butter", 30, 15, TODAY.plusDays(26));

        handler.handle(product);

        assertEquals(29, product.getAvailable());
        verifyNoInteractions(notificationService);
    }

    @Test
    void expiredProductIsUnavailableAndEmptied() {
        Product product = expirable("Milk", 6, 90, TODAY.minusDays(2));

        handler.handle(product);

        assertEquals(0, product.getAvailable());
        verify(notificationService).sendExpirationNotification("Milk", TODAY.minusDays(2));
    }

    @Test
    void productExpiringTodayIsUnavailable() {
        Product product = expirable("Cream", 6, 90, TODAY);

        handler.handle(product);

        assertEquals(0, product.getAvailable());
        verify(notificationService).sendExpirationNotification("Cream", TODAY);
    }

    @Test
    void outOfStockProductTriggersExpirationNotification() {
        Product product = expirable("Yogurt", 0, 5, TODAY.plusDays(10));

        handler.handle(product);

        assertEquals(0, product.getAvailable());
        verify(notificationService).sendExpirationNotification("Yogurt", TODAY.plusDays(10));
    }
}
