package com.unsil.foodrescue.model;

import java.time.*;
import java.util.*;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.io.IOException;
import com.unsil.foodrescue.exception.*;
import com.unsil.foodrescue.service.*;
import com.unsil.foodrescue.ui.*;

public class PackagedFood extends FoodItem {

    public PackagedFood(String id, String name, Donor donor, Unit unit, BigDecimal quantity, Instant declaredExpiry, StorageCondition storage, boolean storageVerified) {
        // TODO [STEP 3.2]: Delegasikan validasi data ke FoodItem.
        super(id, name, donor, unit, quantity, declaredExpiry, storage, storageVerified);
    }

    protected Duration safetyBuffer() {
        // TODO [STEP 3.2]: Gunakan buffer simulasi 0 jam.
        return Duration.ZERO;
    }
}
