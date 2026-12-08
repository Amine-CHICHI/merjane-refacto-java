package com.nimbleways.springboilerplate.controllers;

import static com.nimbleways.springboilerplate.utils.TestProducts.EXPIRABLE_NAME;
import static com.nimbleways.springboilerplate.utils.TestProducts.SEASONAL_NAME;
import static com.nimbleways.springboilerplate.utils.TestProducts.expirable;
import static com.nimbleways.springboilerplate.utils.TestProducts.normal;
import static com.nimbleways.springboilerplate.utils.TestProducts.seasonal;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import com.nimbleways.springboilerplate.entities.Order;
import com.nimbleways.springboilerplate.entities.Product;
import com.nimbleways.springboilerplate.repositories.OrderRepository;
import com.nimbleways.springboilerplate.repositories.ProductRepository;
import com.nimbleways.springboilerplate.services.implementations.NotificationService;

@SpringBootTest
@AutoConfigureMockMvc
class ProcessOrderIntegrationTests {

        @Autowired
        private MockMvc mockMvc;

        @Autowired
        private OrderRepository orderRepository;

        @Autowired
        private ProductRepository productRepository;

        @MockBean
        private NotificationService notificationService;

        @Test
        void processOrder_updates_the_stock_of_every_product_and_notifies() throws Exception {
                LocalDate today = LocalDate.now();
                Product normalInStock = productRepository.save(normal(10, 5));
                Product seasonalAfterSeason = productRepository
                                .save(seasonal(5, 3, today.minusDays(30), today.minusDays(10)));
                Product expired = productRepository.save(expirable(5, 3, today.minusDays(10)));
                Product unknownType = productRepository.save(
                                Product.builder().type("UNKNOWN").name("Unknown product").leadTime(5).available(3)
                                                .build());
                Order order = orderRepository.save(
                                new Order(null, Set.of(normalInStock, seasonalAfterSeason, expired, unknownType)));

                mockMvc.perform(post("/orders/{orderId}/process", order.getId()))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.id").value(order.getId()));

                assertThat(availableOf(normalInStock)).isEqualTo(4);
                assertThat(availableOf(seasonalAfterSeason)).isZero();
                assertThat(availableOf(expired)).isZero();
                assertThat(availableOf(unknownType)).isEqualTo(3);
                verify(notificationService).sendOutOfStockNotification(SEASONAL_NAME);
                verify(notificationService).sendExpirationNotification(EXPIRABLE_NAME, expired.getExpiryDate());
                verifyNoMoreInteractions(notificationService);
        }

        @Test
        void processOrder_returns_404_when_the_order_does_not_exist() throws Exception {
                mockMvc.perform(post("/orders/{orderId}/process", 999_999L))
                                .andExpect(status().isNotFound())
                                .andExpect(jsonPath("$.message").value("Order 999999 not found"));

                verifyNoInteractions(notificationService);
        }

        private int availableOf(Product product) {
                return productRepository.findById(product.getId()).orElseThrow().getAvailable();
        }
}
