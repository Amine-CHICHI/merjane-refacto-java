package com.nimbleways.springboilerplate.exceptions;

public abstract class BusinessException extends RuntimeException {

    protected BusinessException(String message) {
        super(message);
    }
}
