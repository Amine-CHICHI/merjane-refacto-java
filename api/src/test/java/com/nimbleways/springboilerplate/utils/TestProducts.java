package com.nimbleways.springboilerplate.utils;

import java.time.LocalDate;

import com.nimbleways.springboilerplate.entities.Product;

public final class TestProducts {

    public static final String NORMAL_NAME = "Normal product";
    public static final String SEASONAL_NAME = "Seasonal product";
    public static final String EXPIRABLE_NAME = "Expirable product";

    private TestProducts() {
    }

    public static Product normal(int leadTime, int available) {
        return Product.builder().type("NORMAL").name(NORMAL_NAME)
                .leadTime(leadTime).available(available).build();
    }

    public static Product seasonal(int leadTime, int available, LocalDate seasonStart, LocalDate seasonEnd) {
        return Product.builder().type("SEASONAL").name(SEASONAL_NAME)
                .leadTime(leadTime).available(available)
                .seasonStartDate(seasonStart).seasonEndDate(seasonEnd).build();
    }

    public static Product expirable(int leadTime, int available, LocalDate expiryDate) {
        return Product.builder().type("EXPIRABLE").name(EXPIRABLE_NAME)
                .leadTime(leadTime).available(available).expiryDate(expiryDate).build();
    }
}
