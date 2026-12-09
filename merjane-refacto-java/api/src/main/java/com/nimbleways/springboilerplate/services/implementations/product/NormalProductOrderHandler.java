package com.nimbleways.springboilerplate.services.implementations.product;

import com.nimbleways.springboilerplate.entities.Product;
import com.nimbleways.springboilerplate.entities.ProductType;
import com.nimbleways.springboilerplate.services.implementations.NotificationService;
import org.springframework.stereotype.Component;

@Component
public class NormalProductOrderHandler implements ProductOrderHandler {

    private final NotificationService notificationService;

    public NormalProductOrderHandler(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @Override
    public ProductType supportedType() {
        return ProductType.NORMAL;
    }

    @Override
    public void handle(Product product) {
        if (product.isAvailable()) {
            product.decrementAvailability();
        } else if (product.hasLeadTime()) {
            notificationService.sendDelayNotification(product.getLeadTime(), product.getName());
        }
    }
}
