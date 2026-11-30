package com.unsil.foodrescue.model;

import com.unsil.foodrescue.exception.InvalidAllocationException;
import java.util.HashMap;
import java.util.Map;

public final class DistributionCenter {
    private final Map<String, Donor> donors = new HashMap<>();
    private final Map<String, Recipient> recipients = new HashMap<>();
    private final Map<String, FoodItem> inventory = new HashMap<>();
    private final Map<String, DistributionBatch> batches = new HashMap<>();

    public Map<String, Donor> donors() { return Map.copyOf(donors); }
    public Map<String, Recipient> recipients() { return Map.copyOf(recipients); }
    public Map<String, FoodItem> inventory() { return Map.copyOf(inventory); }
    public Map<String, DistributionBatch> batches() { return Map.copyOf(batches); }

    public void addDonor(Donor value) throws InvalidAllocationException {
        add(donors, value.getId(), value);
    }

    public void addRecipient(Recipient value) throws InvalidAllocationException {
        add(recipients, value.getId(), value);
    }

    public void addFoodItem(FoodItem value) throws InvalidAllocationException {
        add(inventory, value.getId(), value);
    }

    public void addDistributionBatch(DistributionBatch value) throws InvalidAllocationException {
        if (value.getItems().isEmpty()) {
            throw new InvalidAllocationException("Batch harus memiliki detail.");
        }
        add(batches, value.getId(), value);
    }

    private static <T> void add(Map<String, T> index, String id, T value)
            throws InvalidAllocationException {
        if (index.putIfAbsent(id, value) != null) {
            throw new InvalidAllocationException("ID duplikat: " + id);
        }
    }
}
