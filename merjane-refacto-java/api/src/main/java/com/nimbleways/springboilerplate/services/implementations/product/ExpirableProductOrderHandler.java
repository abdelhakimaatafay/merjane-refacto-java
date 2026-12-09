package com.nimbleways.springboilerplate.services.implementations.product;

import com.nimbleways.springboilerplate.entities.Product;
import com.nimbleways.springboilerplate.entities.ProductType;
import com.nimbleways.springboilerplate.services.implementations.NotificationService;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDate;

@Component
public class ExpirableProductOrderHandler implements ProductOrderHandler {

    private final NotificationService notificationService;
    private final Clock clock;

    public ExpirableProductOrderHandler(NotificationService notificationService, Clock clock) {
        this.notificationService = notificationService;
        this.clock = clock;
    }

    @Override
    public ProductType supportedType() {
        return ProductType.EXPIRABLE;
    }

    @Override
    public void handle(Product product) {
        LocalDate today = LocalDate.now(clock);

        if (product.isAvailable() && !product.isExpiredOn(today)) {
            product.decrementAvailability();
        } else {
            notificationService.sendExpirationNotification(product.getName(), product.getExpiryDate());
            product.clearAvailability();
        }
    }
}
