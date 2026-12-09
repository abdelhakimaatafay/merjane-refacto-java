package com.nimbleways.springboilerplate.services.implementations.product;

import com.nimbleways.springboilerplate.entities.Product;
import com.nimbleways.springboilerplate.entities.ProductType;

/**
 * Applies the stock rules of one {@link ProductType} when a product of an order is processed.
 */
public interface ProductOrderHandler {

    ProductType supportedType();

    void handle(Product product);
}
