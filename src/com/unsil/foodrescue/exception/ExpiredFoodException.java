package com.unsil.foodrescue.exception;

public class ExpiredFoodException extends Exception {
    private static final long serialVersionUID = 1L;

    public ExpiredFoodException(String message) {
        super(message);
    }
}
