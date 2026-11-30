package com.unsil.foodrescue.model;

import java.time.*;
import java.util.*;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.io.IOException;
import com.unsil.foodrescue.exception.*;
import com.unsil.foodrescue.service.*;
import com.unsil.foodrescue.ui.*;

public class FreshProduce extends FoodItem {
    public FreshProduce(String id, String name, Donor donor, Unit unit,
            BigDecimal quantity, Instant declaredExpiry,
            StorageCondition storage, boolean storageVerified) {
        super(id, name, donor, unit, quantity, declaredExpiry, storage, storageVerified);
    }

    @Override
    protected Duration safetyBuffer() {
        return Duration.ofHours(1);
    }
}


