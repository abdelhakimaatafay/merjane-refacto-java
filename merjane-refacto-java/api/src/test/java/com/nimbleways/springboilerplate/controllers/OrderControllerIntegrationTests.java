package com.nimbleways.springboilerplate.controllers;

import com.nimbleways.springboilerplate.entities.Order;
import com.nimbleways.springboilerplate.entities.Product;
import com.nimbleways.springboilerplate.repositories.OrderRepository;
import com.nimbleways.springboilerplate.repositories.ProductRepository;
import com.nimbleways.springboilerplate.services.implementations.NotificationService;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static com.nimbleways.springboilerplate.utils.ProductFixtures.expirable;
import static com.nimbleways.springboilerplate.utils.ProductFixtures.normal;
import static com.nimbleways.springboilerplate.utils.ProductFixtures.seasonal;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class OrderControllerIntegrationTests {

    private static final LocalDate TODAY = LocalDate.now();

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private NotificationService notificationService;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private ProductRepository productRepository;

    @Test
    void processOrderShouldReturnTheOrderIdAndHandleEveryProduct() throws Exception {
        List<Product> products = productRepository.saveAll(List.of(
                normal("USB Cable", 30, 15),
                normal("USB Dongle", 0, 10),
                expirable("Butter", 30, 15, TODAY.plusDays(26)),
                expirable("Milk", 6, 90, TODAY.minusDays(2)),
                seasonal("Watermelon", 30, 15, TODAY.minusDays(2), TODAY.plusDays(58)),
                seasonal("Grapes", 30, 15, TODAY.plusDays(180), TODAY.plusDays(240))));
        Order order = orderRepository.save(new Order(null, Set.copyOf(products)));

        mockMvc.perform(post("/orders/{orderId}/processOrder", order.getId())
                        .contentType("application/json"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(order.getId()));

        assertEquals(29, reload(products.get(0)).getAvailable());
        assertEquals(0, reload(products.get(1)).getAvailable());
        assertEquals(29, reload(products.get(2)).getAvailable());
        assertEquals(0, reload(products.get(3)).getAvailable());
        assertEquals(29, reload(products.get(4)).getAvailable());
        assertEquals(30, reload(products.get(5)).getAvailable());
        verify(notificationService).sendDelayNotification(10, "USB Dongle");
        verify(notificationService).sendExpirationNotification("Milk", TODAY.minusDays(2));
        verify(notificationService).sendOutOfStockNotification("Grapes");
    }

    @Test
    void processOrderShouldReturnNotFoundWhenOrderDoesNotExist() throws Exception {
        mockMvc.perform(post("/orders/{orderId}/processOrder", Long.MAX_VALUE)
                        .contentType("application/json"))
                .andExpect(status().isNotFound());
    }

    @Nested
    class NormalProduct {

        @Test
        void inStockShouldDecrementAvailability() throws Exception {
            Product product = processOrderWith(normal("Keyboard", 3, 10));

            assertEquals(2, product.getAvailable());
            verifyNoInteractions(notificationService);
        }

        @Test
        void outOfStockWithLeadTimeShouldNotifyDelay() throws Exception {
            Product product = processOrderWith(normal("Mouse", 0, 10));

            assertEquals(0, product.getAvailable());
            assertEquals(10, product.getLeadTime());
            verify(notificationService).sendDelayNotification(10, "Mouse");
        }

        @Test
        void outOfStockWithoutLeadTimeShouldNotNotify() throws Exception {
            Product product = processOrderWith(normal("Screen", 0, 0));

            assertEquals(0, product.getAvailable());
            verifyNoInteractions(notificationService);
        }
    }

    @Nested
    class SeasonalProduct {

        @Test
        void inSeasonAndInStockShouldDecrementAvailability() throws Exception {
            Product product = processOrderWith(seasonal("Watermelon", 5, 15, TODAY.minusDays(2), TODAY.plusDays(58)));

            assertEquals(4, product.getAvailable());
            verifyNoInteractions(notificationService);
        }

        @Test
        void inSeasonOutOfStockWithRestockBeforeSeasonEndShouldNotifyDelay() throws Exception {
            Product product = processOrderWith(seasonal("Melon", 0, 15, TODAY.minusDays(2), TODAY.plusDays(58)));

            assertEquals(0, product.getAvailable());
            verify(notificationService).sendDelayNotification(15, "Melon");
            verify(notificationService, never()).sendOutOfStockNotification(anyString());
        }

        @Test
        void inSeasonOutOfStockWithRestockAfterSeasonEndShouldNotifyOutOfStock() throws Exception {
            Product product = processOrderWith(seasonal("Peach", 0, 30, TODAY.minusDays(2), TODAY.plusDays(10)));

            assertEquals(0, product.getAvailable());
            verify(notificationService).sendOutOfStockNotification("Peach");
            verify(notificationService, never()).sendDelayNotification(anyInt(), anyString());
        }

        @Test
        void beforeSeasonShouldNotifyOutOfStockAndKeepStock() throws Exception {
            Product product = processOrderWith(seasonal("Grapes", 30, 15, TODAY.plusDays(180), TODAY.plusDays(240)));

            assertEquals(30, product.getAvailable());
            verify(notificationService).sendOutOfStockNotification("Grapes");
        }

        @Test
        void afterSeasonShouldNotifyOutOfStockAndEmptyStock() throws Exception {
            Product product = processOrderWith(seasonal("Cherry", 30, 15, TODAY.minusDays(90), TODAY.minusDays(10)));

            assertEquals(0, product.getAvailable());
            verify(notificationService).sendOutOfStockNotification("Cherry");
        }
    }

    @Nested
    class ExpirableProduct {

        @Test
        void notExpiredAndInStockShouldDecrementAvailability() throws Exception {
            Product product = processOrderWith(expirable("Butter", 30, 15, TODAY.plusDays(26)));

            assertEquals(29, product.getAvailable());
            verifyNoInteractions(notificationService);
        }

        @Test
        void expiredShouldNotifyExpirationAndEmptyStock() throws Exception {
            Product product = processOrderWith(expirable("Milk", 6, 90, TODAY.minusDays(2)));

            assertEquals(0, product.getAvailable());
            verify(notificationService).sendExpirationNotification("Milk", TODAY.minusDays(2));
        }

        @Test
        void outOfStockShouldNotifyExpiration() throws Exception {
            Product product = processOrderWith(expirable("Yogurt", 0, 5, TODAY.plusDays(10)));

            assertEquals(0, product.getAvailable());
            verify(notificationService).sendExpirationNotification("Yogurt", TODAY.plusDays(10));
            verify(notificationService, never()).sendDelayNotification(anyInt(), any());
        }
    }

    private Product processOrderWith(Product product) throws Exception {
        Product savedProduct = productRepository.save(product);
        Order order = orderRepository.save(new Order(null, Set.of(savedProduct)));

        mockMvc.perform(post("/orders/{orderId}/processOrder", order.getId())
                        .contentType("application/json"))
                .andExpect(status().isOk());

        return reload(savedProduct);
    }

    private Product reload(Product product) {
        return productRepository.findById(product.getId()).orElseThrow();
    }
}
