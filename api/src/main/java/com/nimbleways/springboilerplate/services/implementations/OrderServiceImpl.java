package com.nimbleways.springboilerplate.services.implementations;

import java.time.LocalDate;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.nimbleways.springboilerplate.entities.Order;
import com.nimbleways.springboilerplate.entities.Product;
import com.nimbleways.springboilerplate.entities.ProductType;
import com.nimbleways.springboilerplate.exceptions.OrderNotFoundException;
import com.nimbleways.springboilerplate.repositories.OrderRepository;
import com.nimbleways.springboilerplate.services.OrderService;
import com.nimbleways.springboilerplate.services.ProductService;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final ProductService productService;

    @Override
    @Transactional
    public void processOrder(Long orderId) {
        Order order = orderRepository.findById(orderId).orElseThrow(() -> new OrderNotFoundException(orderId));
        LocalDate today = LocalDate.now();
        order.getItems()
                .forEach(product -> processProduct(product, today));
    }

    private void processProduct(Product product, LocalDate today) {
        Optional<ProductType> type = ProductType.from(product.getType());
        if (type.isEmpty()) {
            log.warn("Product {} has an unknown type '{}'", product.getId(), product.getType());
            return;
        }
        switch (type.get()) {
            case NORMAL -> productService.handleNormalProduct(product);
            case SEASONAL -> productService.handleSeasonalProduct(product, today);
            case EXPIRABLE -> productService.handleExpirableProduct(product, today);
        }
    }
}
