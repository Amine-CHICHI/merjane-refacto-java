package com.nimbleways.springboilerplate.exceptions;

public class OrderNotFoundException extends BusinessException {

    public OrderNotFoundException(Long orderId) {
        super("Order " + orderId + " not found");
    }
}
