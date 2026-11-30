package com.unsil.foodrescue.model;

import java.time.*;
import java.util.*;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.io.IOException;
import com.unsil.foodrescue.exception.*;
import com.unsil.foodrescue.service.*;
import com.unsil.foodrescue.ui.*;

public class Recipient {
    private String id;
    private String name;
    private RecipientCategory category;
    private int vulnerability;
    private int urgency;
    private Unit unit;
    private BigDecimal remainingDemand;
    private Set<StorageCondition> acceptedStorage;

    public Recipient(String id, String name, RecipientCategory category, int vulnerability, int urgency, Unit unit, BigDecimal remainingDemand, Set<StorageCondition> acceptedStorage) {
        // TODO [STEP 2.1]: Validasi ID, level 1-5, satuan dan kebutuhan serta salin set.
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public RecipientCategory getCategory() {
        return category;
    }

    public int getVulnerability() {
        return vulnerability;
    }

    public int getUrgency() {
        return urgency;
    }

    public Unit getUnit() {
        return unit;
    }

    public BigDecimal getRemainingDemand() {
        return remainingDemand;
    }

    public Set<StorageCondition> getAcceptedStorage() {
        return Set.copyOf(acceptedStorage);
    }

    public void reserveDemand(BigDecimal quantity) throws InvalidAllocationException {
        // TODO [STEP 2.1]: Kurangi kebutuhan setelah validasi kuantitas dan batas.
    }

    public void restoreDemand(BigDecimal quantity) {
        // TODO [STEP 2.1]: Pulihkan tepat sekali ketika batch dibatalkan.
    }
}
