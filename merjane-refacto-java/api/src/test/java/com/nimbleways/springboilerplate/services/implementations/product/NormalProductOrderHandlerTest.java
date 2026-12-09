package com.nimbleways.springboilerplate.services.implementations.product;

import com.nimbleways.springboilerplate.entities.Product;
import com.nimbleways.springboilerplate.entities.ProductType;
import com.nimbleways.springboilerplate.services.implementations.NotificationService;
import com.nimbleways.springboilerplate.utils.Annotations.UnitTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static com.nimbleways.springboilerplate.utils.ProductFixtures.normal;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@UnitTest
@ExtendWith(MockitoExtension.class)
class NormalProductOrderHandlerTest {

    @Mock
    private NotificationService notificationService;

    @InjectMocks
    private NormalProductOrderHandler handler;

    @Test
    void supportsNormalProducts() {
        assertEquals(ProductType.NORMAL, handler.supportedType());
    }

    @Test
    void inStockProductIsSold() {
        Product product = normal("USB Cable", 30, 15);

        handler.handle(product);

        assertEquals(29, product.getAvailable());
        verifyNoInteractions(notificationService);
    }

    @Test
    void outOfStockProductWithLeadTimeTriggersDelayNotification() {
        Product product = normal("USB Dongle", 0, 10);

        handler.handle(product);

        assertEquals(0, product.getAvailable());
        verify(notificationService).sendDelayNotification(10, "USB Dongle");
    }

    @Test
    void outOfStockProductWithoutLeadTimeIsIgnored() {
        Product product = normal("USB Dongle", 0, 0);

        handler.handle(product);

        assertEquals(0, product.getAvailable());
        verifyNoInteractions(notificationService);
    }
}
