package com.unsil.foodrescue.model;

import com.unsil.foodrescue.exception.InvalidAllocationException;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class DistributionBatch {
    private final String id;
    private final Instant eta;
    private BatchStatus status = BatchStatus.PLANNED;
    private Instant receivedAt;
    private final List<AllocationItem> items = new ArrayList<>();

    public DistributionBatch(String id, Instant eta) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("ID batch wajib diisi.");
        }
        this.id = id.strip();
        this.eta = Objects.requireNonNull(eta, "ETA wajib diisi.");
    }

    public String getId() { return id; }
    public Instant getEta() { return eta; }
    public BatchStatus getStatus() { return status; }
    public Instant getReceivedAt() { return receivedAt; }
    public List<AllocationItem> getItems() { return List.copyOf(items); }

    public void addItem(FoodItem food, Recipient recipient, BigDecimal quantity, double score)
            throws InvalidAllocationException {
        requirePlanned();
        if (food == null || recipient == null || quantity == null || quantity.signum() <= 0
                || !food.getUnit().accepts(quantity) || food.getUnit() != recipient.getUnit()
                || !recipient.getAcceptedStorage().contains(food.getStorage())
                || !Double.isFinite(score) || score < 0 || score > 100) {
            throw new InvalidAllocationException("Detail alokasi tidak valid.");
        }
        for (AllocationItem item : items) {
            if (item.getFood() != food || item.getRecipient().getId().equals(recipient.getId())) {
                throw new InvalidAllocationException("Batch harus memakai satu lot dan penerima unik.");
            }
        }
        items.add(new AllocationItem(food, recipient, quantity, score));
    }

    public void confirm(Instant receivedAt) throws InvalidAllocationException {
        requirePlanned();
        if (receivedAt == null) {
            throw new InvalidAllocationException("Waktu penerimaan wajib diisi.");
        }
        this.receivedAt = receivedAt;
        status = BatchStatus.RECEIVED;
    }

    public void cancel() throws InvalidAllocationException {
        requirePlanned();
        status = BatchStatus.CANCELLED;
    }

    private void requirePlanned() throws InvalidAllocationException {
        if (status != BatchStatus.PLANNED) {
            throw new InvalidAllocationException("Batch " + id + " berstatus " + status + ".");
        }
    }
}
