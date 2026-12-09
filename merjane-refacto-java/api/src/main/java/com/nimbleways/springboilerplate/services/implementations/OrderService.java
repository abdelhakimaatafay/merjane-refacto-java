package com.nimbleways.springboilerplate.services.implementations;

import com.nimbleways.springboilerplate.entities.Order;
import com.nimbleways.springboilerplate.entities.Product;
import com.nimbleways.springboilerplate.entities.ProductType;
import com.nimbleways.springboilerplate.repositories.OrderRepository;
import com.nimbleways.springboilerplate.repositories.ProductRepository;
import com.nimbleways.springboilerplate.services.exceptions.OrderNotFoundException;
import com.nimbleways.springboilerplate.services.implementations.product.ProductOrderHandler;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final Map<ProductType, ProductOrderHandler> handlersByType = new EnumMap<>(ProductType.class);

    public OrderService(OrderRepository orderRepository,
                        ProductRepository productRepository,
                        List<ProductOrderHandler> handlers) {
        this.orderRepository = orderRepository;
        this.productRepository = productRepository;
        handlers.forEach(handler -> handlersByType.put(handler.supportedType(), handler));
        for (ProductType type : ProductType.values()) {
            if (!handlersByType.containsKey(type)) {
                throw new IllegalStateException("No ProductOrderHandler registered for product type " + type);
            }
        }
    }

    @Transactional
    public Order processOrder(Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException(orderId));

        for (Product product : order.getItems()) {
            handlersByType.get(product.getType()).handle(product);
        }
        productRepository.saveAll(order.getItems());

        return order;
    }
}
