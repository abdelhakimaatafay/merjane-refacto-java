package com.nimbleways.springboilerplate.services.implementations;

import com.nimbleways.springboilerplate.entities.Order;
import com.nimbleways.springboilerplate.entities.Product;
import com.nimbleways.springboilerplate.entities.ProductType;
import com.nimbleways.springboilerplate.repositories.OrderRepository;
import com.nimbleways.springboilerplate.repositories.ProductRepository;
import com.nimbleways.springboilerplate.services.exceptions.OrderNotFoundException;
import com.nimbleways.springboilerplate.services.implementations.product.ProductOrderHandler;
import com.nimbleways.springboilerplate.utils.Annotations.UnitTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static com.nimbleways.springboilerplate.utils.ProductFixtures.expirable;
import static com.nimbleways.springboilerplate.utils.ProductFixtures.normal;
import static com.nimbleways.springboilerplate.utils.ProductFixtures.seasonal;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@UnitTest
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class OrderServiceTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 6, 15);

    @Mock
    private OrderRepository orderRepository;
    @Mock
    private ProductRepository productRepository;

    private final ProductOrderHandler normalHandler = handlerFor(ProductType.NORMAL);
    private final ProductOrderHandler seasonalHandler = handlerFor(ProductType.SEASONAL);
    private final ProductOrderHandler expirableHandler = handlerFor(ProductType.EXPIRABLE);

    private OrderService orderService;

    @BeforeEach
    void setUp() {
        orderService = new OrderService(orderRepository, productRepository,
                List.of(normalHandler, seasonalHandler, expirableHandler));
    }

    @Test
    void processOrderDelegatesEachProductToItsTypeHandlerAndSavesThem() {
        Product cable = normal("USB Cable", 30, 15);
        Product melon = seasonal("Watermelon", 30, 15, TODAY.minusDays(2), TODAY.plusDays(58));
        Product milk = expirable("Milk", 6, 90, TODAY.minusDays(2));
        Set<Product> items = Set.of(cable, melon, milk);
        Order order = new Order(1L, items);
        when(orderRepository.findById(1L)).thenReturn(Optional.of(order));

        Order processedOrder = orderService.processOrder(1L);

        assertSame(order, processedOrder);
        verify(normalHandler).handle(cable);
        verify(seasonalHandler).handle(melon);
        verify(expirableHandler).handle(milk);
        verify(productRepository).saveAll(items);
    }

    @Test
    void processOrderFailsWhenOrderDoesNotExist() {
        when(orderRepository.findById(42L)).thenReturn(Optional.empty());

        assertThrows(OrderNotFoundException.class, () -> orderService.processOrder(42L));
        verify(productRepository, never()).saveAll(any());
    }

    @Test
    void creationFailsWhenAProductTypeHasNoHandler() {
        List<ProductOrderHandler> incompleteHandlers = List.of(normalHandler);

        assertThrows(IllegalStateException.class,
                () -> new OrderService(orderRepository, productRepository, incompleteHandlers));
    }

    private static ProductOrderHandler handlerFor(ProductType type) {
        ProductOrderHandler handler = mock(ProductOrderHandler.class);
        when(handler.supportedType()).thenReturn(type);
        return handler;
    }
}
