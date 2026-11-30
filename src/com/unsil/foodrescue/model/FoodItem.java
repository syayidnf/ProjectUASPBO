package com.unsil.foodrescue.model;

import com.unsil.foodrescue.exception.InsufficientStockException;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;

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
        this(id, name, donor, unit, quantity, declaredExpiry, storage, storageVerified,
                storageVerified ? FoodStatus.AVAILABLE : FoodStatus.REJECTED);
        if (quantity.signum() == 0) {
            throw new IllegalArgumentException("Kuantitas lot baru harus positif.");
        }
    }

    FoodItem(String id, String name, Donor donor, Unit unit, BigDecimal quantity,
             Instant declaredExpiry, StorageCondition storage, boolean storageVerified,
             FoodStatus status) {
        this.id = requireText(id, "ID makanan");
        this.name = requireText(name, "Nama makanan");
        if (donor == null || unit == null || declaredExpiry == null || storage == null) {
            throw new IllegalArgumentException("Donor, satuan, batas waktu, dan kondisi penyimpanan wajib diisi.");
        }
        if (!unit.accepts(quantity) || status == null
                || (status == FoodStatus.AVAILABLE && quantity.signum() == 0)
                || (status == FoodStatus.DEPLETED && quantity.signum() != 0)
                || (!storageVerified && status != FoodStatus.REJECTED)) {
            throw new IllegalArgumentException("Kuantitas atau status lot tidak konsisten.");
        }
        this.donor = donor;
        this.unit = unit;
        this.quantity = quantity;
        this.declaredExpiry = declaredExpiry;
        this.storage = storage;
        this.storageVerified = storageVerified;
        this.status = status;
    }

    private static String requireText(String value, String field) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(field + " tidak boleh kosong.");
        }
        return value.trim();
    }

    public static FoodItem fromSnapshot(String type, String id, String name, Donor donor,
            Unit unit, BigDecimal quantity, Instant expiry, StorageCondition storage,
            boolean verified, FoodStatus status) {
        return switch (type) {
            case "PREPARED_MEAL" -> new PreparedMeal(id, name, donor, unit, quantity, expiry, storage, verified, status);
            case "PACKAGED_FOOD" -> new PackagedFood(id, name, donor, unit, quantity, expiry, storage, verified, status);
            case "FRESH_PRODUCE" -> new FreshProduce(id, name, donor, unit, quantity, expiry, storage, verified, status);
            default -> throw new IllegalArgumentException("Tipe lot tidak dikenal: " + type);
        };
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
        Duration remaining = Duration.between(now, safeUntil());
        double hoursRemaining = (remaining.getSeconds() + remaining.getNano() / 1_000_000_000.0) / 3600.0;
        double urgency = 1.0 - hoursRemaining / 24.0;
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
        if (!unit.accepts(amount) || amount.signum() <= 0) {
            throw new InsufficientStockException("Jumlah reservasi harus lebih besar dari nol.");
        }
        if (status != FoodStatus.AVAILABLE || amount.compareTo(quantity) > 0) {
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
        if (!unit.accepts(amount) || amount.signum() <= 0) {
            throw new IllegalArgumentException("Jumlah pemulihan harus lebih besar dari nol.");
        }
        quantity = quantity.add(amount);

        if (status == FoodStatus.REJECTED || !storageVerified) {
            status = FoodStatus.REJECTED;
        } else if (status == FoodStatus.EXPIRED || !now.isBefore(safeUntil())) {
            status = FoodStatus.EXPIRED;
        } else {
            status = FoodStatus.AVAILABLE;
        }
    }
}
