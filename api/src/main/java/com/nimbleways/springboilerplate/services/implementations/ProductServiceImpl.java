package com.nimbleways.springboilerplate.services.implementations;

import java.time.LocalDate;

import org.springframework.stereotype.Service;

import com.nimbleways.springboilerplate.entities.Product;
import com.nimbleways.springboilerplate.repositories.ProductRepository;
import com.nimbleways.springboilerplate.services.ProductService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {

    private final ProductRepository productRepository;
    private final NotificationService notificationService;

    @Override
    public void handleNormalProduct(Product product) {
        if (product.isInStock()) {
            product.decrementStock();
            productRepository.save(product);
        } else if (product.hasLeadTime()) {
            notificationService.sendDelayNotification(product.getLeadTime(), product.getName());
        }
    }

    @Override
    public void handleSeasonalProduct(Product product, LocalDate today) {
        if (product.isInSeason(today) && product.isInStock()) {
            product.decrementStock();
            productRepository.save(product);
        } else if (!product.canBeRestockedBeforeSeasonEnds(today)) {
            notificationService.sendOutOfStockNotification(product.getName());
            product.markUnavailable();
            productRepository.save(product);
        } else if (product.isBeforeSeason(today)) {
            notificationService.sendOutOfStockNotification(product.getName());
        } else {
            notificationService.sendDelayNotification(product.getLeadTime(), product.getName());
        }
    }

    @Override
    public void handleExpirableProduct(Product product, LocalDate today) {
        if (product.isInStock() && !product.isExpired(today)) {
            product.decrementStock();
        } else {
            notificationService.sendExpirationNotification(product.getName(), product.getExpiryDate());
            product.markUnavailable();
        }
        productRepository.save(product);
    }
}
