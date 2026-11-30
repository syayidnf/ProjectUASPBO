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
    private String id;
    private String name;
    private Donor donor;
    private Unit unit;
    private BigDecimal quantity;
    private Instant declaredExpiry;
    private StorageCondition storage;
    private boolean storageVerified;
    private FoodStatus status;

    protected FoodItem(String id, String name, Donor donor, Unit unit, BigDecimal quantity, Instant declaredExpiry, StorageCondition storage, boolean storageVerified) {
        // TODO [STEP 3.1]: Validasi data dasar dan inisialisasi status AVAILABLE.
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public Donor getDonor() {
        return donor;
    }

    public Unit getUnit() {
        return unit;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public Instant getDeclaredExpiry() {
        return declaredExpiry;
    }

    public StorageCondition getStorage() {
        return storage;
    }

    public FoodStatus getStatus() {
        return status;
    }

    public boolean isStorageVerified() {
        return storageVerified;
    }

    public void setStatus(FoodStatus status) {
        // TODO [STEP 3.1]: Terapkan transisi yang diizinkan.
    }

    protected abstract Duration safetyBuffer();

    public Instant safeUntil() {
        // TODO [STEP 3.1]: Kurangi declaredExpiry dengan safetyBuffer.
        return null;
    }

    public double urgencyAt(Instant now) {
        // TODO [STEP 3.1]: U = clamp(1 - jam tersisa / 24, 0, 1).
        return 0.0;
    }

    public boolean canDistributeAt(Instant eta) {
        // TODO [STEP 3.1]: Wajib kondisi penyimpanan valid dan ETA sebelum safeUntil.
        return false;
    }

    public void reserve(BigDecimal amount) throws InsufficientStockException {
        // TODO [STEP 3.1]: Tolak nol atau lebih besar dari stok, lalu kurangi stok dan tandai DEPLETED bila nol.
    }

    public void restore(BigDecimal amount) {
        // TODO [STEP 3.1]: Pulihkan kuantitas setelah pembatalan dan tetapkan status sesuai kelayakan.
    }
}
