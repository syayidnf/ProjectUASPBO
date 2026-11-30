package com.unsil.foodrescue.model;

import java.math.BigDecimal;

public enum Unit {
    PORTION(0), KG(3);

    private final int decimalPlaces;

    Unit(int decimalPlaces) {
        this.decimalPlaces = decimalPlaces;
    }

    public boolean accepts(BigDecimal amount) {
        return amount != null && amount.signum() >= 0
                && amount.stripTrailingZeros().scale() <= decimalPlaces;
    }
}
