package com.unsil.foodrescue.model;

import java.math.BigDecimal;

public final class AllocationItem {
    private final FoodItem food;
    private final Recipient recipient;
    private final BigDecimal quantity;
    private final double score;

    AllocationItem(FoodItem food, Recipient recipient, BigDecimal quantity, double score) {
        this.food = food;
        this.recipient = recipient;
        this.quantity = quantity;
        this.score = score;
    }

    public FoodItem getFood() { return food; }
    public Recipient getRecipient() { return recipient; }
    public BigDecimal getQuantity() { return quantity; }
    public double getScore() { return score; }
}
