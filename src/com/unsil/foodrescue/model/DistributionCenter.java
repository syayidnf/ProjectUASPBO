package com.unsil.foodrescue.model;

import java.time.*;
import java.util.*;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.io.IOException;
import com.unsil.foodrescue.exception.*;
import com.unsil.foodrescue.service.*;
import com.unsil.foodrescue.ui.*;

public class DistributionCenter {
    private final Map<String, Donor> donors = new HashMap<>();
    private final Map<String, Recipient> recipients = new HashMap<>();
    private final Map<String, FoodItem> inventory = new HashMap<>();
    private final Map<String, DistributionBatch> batches = new HashMap<>();

    public Map<String, Donor> donors() {
        return Map.copyOf(donors);
    }

    public Map<String, Recipient> recipients() {
        return Map.copyOf(recipients);
    }

    public Map<String, FoodItem> inventory() {
        return Map.copyOf(inventory);
    }

    public Map<String, DistributionBatch> batches() {
        return Map.copyOf(batches);
    }

    public void addDonor(Donor value) throws InvalidAllocationException {
        // TODO [STEP 4.3]: Tolak ID duplikat sebelum memasukkan objek ke donors.
    }

    public void addRecipient(Recipient value) throws InvalidAllocationException {
        // TODO [STEP 4.3]: Tolak ID duplikat sebelum memasukkan objek ke recipients.
    }

    public void addFoodItem(FoodItem value) throws InvalidAllocationException {
        // TODO [STEP 4.3]: Tolak ID duplikat sebelum memasukkan objek ke inventory.
    }

    public void addDistributionBatch(DistributionBatch value) throws InvalidAllocationException {
        // TODO [STEP 4.3]: Tolak ID duplikat sebelum memasukkan objek ke batches.
    }
}
