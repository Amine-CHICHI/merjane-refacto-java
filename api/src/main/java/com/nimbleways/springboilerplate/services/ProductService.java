package com.nimbleways.springboilerplate.services;

import java.time.LocalDate;

import com.nimbleways.springboilerplate.entities.Product;

public interface ProductService {

    void handleNormalProduct(Product product);

    void handleSeasonalProduct(Product product, LocalDate today);

    void handleExpirableProduct(Product product, LocalDate today);
}
