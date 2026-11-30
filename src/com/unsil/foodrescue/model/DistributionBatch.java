package com.unsil.foodrescue.model;

import java.time.*;
import java.util.*;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.io.IOException;
import com.unsil.foodrescue.exception.*;
import com.unsil.foodrescue.service.*;
import com.unsil.foodrescue.ui.*;

public class DistributionBatch {
    private String id;
    private Instant eta;
    private BatchStatus status;
    private Instant receivedAt;
    private final List<AllocationItem> items = new ArrayList<>();

    public DistributionBatch(String id, Instant eta) {
        // TODO [STEP 4.2]: Validasi ID dan ETA, tetapkan PLANNED.
    }

    public String getId() {
        return id;
    }

    public Instant getEta() {
        return eta;
    }

    public BatchStatus getStatus() {
        return status;
    }

    public Instant getReceivedAt() {
        return receivedAt;
    }

    public List<AllocationItem> getItems() {
        return List.copyOf(items);
    }

    public void addItem(FoodItem food, Recipient recipient, BigDecimal quantity, double score) throws InvalidAllocationException {
        // TODO [STEP 4.2]: Buat detail dari dalam batch sesudah validasi.
    }

    public void confirm(Instant receivedAt) throws InvalidAllocationException {
        // TODO [STEP 4.2]: Hanya batch PLANNED boleh menjadi RECEIVED.
    }

    public void cancel() throws InvalidAllocationException {
        // TODO [STEP 4.2]: Hanya batch PLANNED boleh menjadi CANCELLED.
    }
}
