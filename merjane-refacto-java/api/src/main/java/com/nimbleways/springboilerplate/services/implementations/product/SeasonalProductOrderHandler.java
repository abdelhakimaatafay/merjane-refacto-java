package com.nimbleways.springboilerplate.services.implementations.product;

import com.nimbleways.springboilerplate.entities.Product;
import com.nimbleways.springboilerplate.entities.ProductType;
import com.nimbleways.springboilerplate.services.implementations.NotificationService;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.LocalDate;

@Component
public class SeasonalProductOrderHandler implements ProductOrderHandler {

    private final NotificationService notificationService;
    private final Clock clock;

    public SeasonalProductOrderHandler(NotificationService notificationService, Clock clock) {
        this.notificationService = notificationService;
        this.clock = clock;
    }

    @Override
    public ProductType supportedType() {
        return ProductType.SEASONAL;
    }

    @Override
    public void handle(Product product) {
        LocalDate today = LocalDate.now(clock);

        if (product.isInSeasonOn(today) && product.isAvailable()) {
            product.decrementAvailability();
        } else if (product.isRestockedAfterSeasonEnd(today)) {
            notificationService.sendOutOfStockNotification(product.getName());
            product.clearAvailability();
        } else if (product.isSeasonNotStartedOn(today)) {
            notificationService.sendOutOfStockNotification(product.getName());
        } else {
            notificationService.sendDelayNotification(product.getLeadTime(), product.getName());
        }
    }
}
