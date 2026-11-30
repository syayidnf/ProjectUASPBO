package com.unsil.foodrescue.model;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;

public class FreshProduce extends FoodItem {
    public FreshProduce(String id, String name, Donor donor, Unit unit,
            BigDecimal quantity, Instant declaredExpiry,
            StorageCondition storage, boolean storageVerified) {
        super(id, name, donor, unit, quantity, declaredExpiry, storage, storageVerified);
    }

    FreshProduce(String id, String name, Donor donor, Unit unit,
            BigDecimal quantity, Instant declaredExpiry, StorageCondition storage,
            boolean storageVerified, FoodStatus status) {
        super(id, name, donor, unit, quantity, declaredExpiry, storage, storageVerified, status);
    }

    @Override
    protected Duration safetyBuffer() {
        return Duration.ofHours(1);
    }
}
