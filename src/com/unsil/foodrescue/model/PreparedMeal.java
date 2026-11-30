package com.unsil.foodrescue.model;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;

public class PreparedMeal extends FoodItem {
    public PreparedMeal(String id, String name, Donor donor, Unit unit,
            BigDecimal quantity, Instant declaredExpiry,
            StorageCondition storage, boolean storageVerified) {
        super(id, name, donor, unit, quantity, declaredExpiry, storage, storageVerified);
    }

    PreparedMeal(String id, String name, Donor donor, Unit unit,
            BigDecimal quantity, Instant declaredExpiry, StorageCondition storage,
            boolean storageVerified, FoodStatus status) {
        super(id, name, donor, unit, quantity, declaredExpiry, storage, storageVerified, status);
    }

    @Override
    protected Duration safetyBuffer() {
        return Duration.ofHours(2);
    }
}
