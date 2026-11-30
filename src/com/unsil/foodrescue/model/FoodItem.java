package com.unsil.foodrescue.model;

import java.time.*;
import java.util.*;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.io.IOException;
import com.unsil.foodrescue.exception.*;
import com.unsil.foodrescue.service.*;
import com.unsil.foodrescue.ui.*;

public abstract class FoodItem implements Prioritizable, Distributable {
    private final String id;
    private final String name;
    private final Donor donor;
    private final Unit unit;
    private BigDecimal quantity;
    private final Instant declaredExpiry;
    private final StorageCondition storage;
    private final boolean storageVerified;
    private FoodStatus status;

    protected FoodItem(String id, String name, Donor donor, Unit unit,
            BigDecimal quantity, Instant declaredExpiry,
            StorageCondition storage, boolean storageVerified) {
        this.id = requireText(id, "ID makanan");
        this.name = requireText(name, "Nama makanan");
        if (donor == null || unit == null || declaredExpiry == null || storage == null) {
            throw new IllegalArgumentException("Donor, satuan, batas waktu, dan kondisi penyimpanan wajib diisi.");
        }
        validateQuantity(quantity, unit);
        this.donor = donor;
        this.unit = unit;
        this.quantity = quantity;
        this.declaredExpiry = declaredExpiry;
        this.storage = storage;
        this.storageVerified = storageVerified;
        this.status = storageVerified ? FoodStatus.AVAILABLE : FoodStatus.REJECTED;
    }

    private static String requireText(String value, String field) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(field + " tidak boleh kosong.");
        }
        return value.trim();
    }

    private static void validateQuantity(BigDecimal amount, Unit unit) {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Kuantitas makanan harus lebih besar dari nol.");
        }
        if (unit == Unit.PORTION && amount.stripTrailingZeros().scale() > 0) {
            throw new IllegalArgumentException("Kuantitas PORTION harus berupa bilangan bulat.");
        }
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public Donor getDonor() { return donor; }
    public Unit getUnit() { return unit; }
    public BigDecimal getQuantity() { return quantity; }
    public Instant getDeclaredExpiry() { return declaredExpiry; }
    public StorageCondition getStorage() { return storage; }
    public FoodStatus getStatus() { return status; }
    public boolean isStorageVerified() { return storageVerified; }

    public void setStatus(FoodStatus newStatus) {
        if (newStatus == null) {
            throw new IllegalArgumentException("Status makanan tidak boleh null.");
        }
        if (newStatus == status) {
            return;
        }

        boolean allowed = switch (status) {
            case AVAILABLE -> newStatus == FoodStatus.DEPLETED
                    || newStatus == FoodStatus.REJECTED
                    || newStatus == FoodStatus.EXPIRED;
            case DEPLETED -> newStatus == FoodStatus.AVAILABLE
                    || newStatus == FoodStatus.EXPIRED;
            case REJECTED, EXPIRED -> false;
        };
        if (!allowed) {
            throw new IllegalStateException("Transisi status makanan tidak diizinkan: "
                    + status + " -> " + newStatus);
        }
        status = newStatus;
    }

    protected abstract Duration safetyBuffer();

    public Instant safeUntil() {
        return declaredExpiry.minus(safetyBuffer());
    }

    @Override
    public double urgencyAt(Instant now) {
        if (now == null) {
            throw new IllegalArgumentException("Waktu simulasi tidak boleh null.");
        }
        double hoursRemaining = Duration.between(now, safeUntil()).toMillis() / 3_600_000.0;
        double urgency = 1.0 - (hoursRemaining / 24.0);
        return Math.max(0.0, Math.min(1.0, urgency));
    }

    @Override
    public boolean canDistributeAt(Instant eta) {
        return eta != null
                && storageVerified
                && status == FoodStatus.AVAILABLE
                && eta.isBefore(safeUntil());
    }

    public void reserve(BigDecimal amount) throws InsufficientStockException {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new InsufficientStockException("Jumlah reservasi harus lebih besar dari nol.");
        }
        if (unit == Unit.PORTION && amount.stripTrailingZeros().scale() > 0) {
            throw new InsufficientStockException("Jumlah PORTION harus berupa bilangan bulat.");
        }
        if (amount.compareTo(quantity) > 0) {
            throw new InsufficientStockException("Stok makanan tidak mencukupi.");
        }
        quantity = quantity.subtract(amount);
        if (quantity.compareTo(BigDecimal.ZERO) == 0) {
            status = FoodStatus.DEPLETED;
        }
    }

    public void restore(BigDecimal amount) {
        restore(amount, Instant.now());
    }

    public void restore(BigDecimal amount, Instant now) {
        if (now == null) {
            throw new IllegalArgumentException("Waktu simulasi tidak boleh null.");
        }
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Jumlah pemulihan harus lebih besar dari nol.");
        }
        if (unit == Unit.PORTION && amount.stripTrailingZeros().scale() > 0) {
            throw new IllegalArgumentException("Jumlah PORTION harus berupa bilangan bulat.");
        }
        quantity = quantity.add(amount);

        if (!storageVerified) {
            status = FoodStatus.REJECTED;
        } else if (!now.isBefore(safeUntil())) {
            status = FoodStatus.EXPIRED;
        } else {
            status = FoodStatus.AVAILABLE;
        }
    }
}

