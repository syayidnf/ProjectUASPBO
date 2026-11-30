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
    private final String id;
    private final String name;
    private final RecipientCategory category;
    private final int vulnerability;
    private final int urgency;
    private final Unit unit;
    private BigDecimal remainingDemand;
    private final Set<StorageCondition> acceptedStorage;

    public Recipient(String id, String name, RecipientCategory category,
            int vulnerability, int urgency, Unit unit,
            BigDecimal remainingDemand, Set<StorageCondition> acceptedStorage) {
        this.id = requireText(id, "ID penerima");
        this.name = requireText(name, "Nama penerima");
        this.category = requireNonNull(category, "Kategori penerima");
        validateLevel(vulnerability, "Vulnerability");
        validateLevel(urgency, "Urgency");
        this.vulnerability = vulnerability;
        this.urgency = urgency;
        this.unit = requireNonNull(unit, "Satuan kebutuhan");

        if (remainingDemand == null || remainingDemand.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("Kebutuhan tersisa tidak boleh negatif atau null.");
        }
        this.remainingDemand = remainingDemand;

        if (acceptedStorage == null) {
            throw new IllegalArgumentException("Daftar penyimpanan yang diterima tidak boleh null.");
        }
        this.acceptedStorage = Set.copyOf(acceptedStorage);
    }

    private static String requireText(String value, String field) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(field + " tidak boleh kosong.");
        }
        return value.trim();
    }

    private static <T> T requireNonNull(T value, String field) {
        if (value == null) {
            throw new IllegalArgumentException(field + " tidak boleh null.");
        }
        return value;
    }

    private static void validateLevel(int value, String field) {
        if (value < 1 || value > 5) {
            throw new IllegalArgumentException(field + " harus berada pada rentang 1 sampai 5.");
        }
    }

    private void validateQuantity(BigDecimal quantity) throws InvalidAllocationException {
        if (quantity == null || quantity.compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidAllocationException("Kuantitas harus lebih besar dari nol.");
        }
        if (unit == Unit.PORTION && quantity.stripTrailingZeros().scale() > 0) {
            throw new InvalidAllocationException("Kebutuhan PORTION harus berupa bilangan bulat.");
        }
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public RecipientCategory getCategory() { return category; }
    public int getVulnerability() { return vulnerability; }
    public int getUrgency() { return urgency; }
    public Unit getUnit() { return unit; }
    public BigDecimal getRemainingDemand() { return remainingDemand; }
    public Set<StorageCondition> getAcceptedStorage() { return Set.copyOf(acceptedStorage); }

    public void reserveDemand(BigDecimal quantity) throws InvalidAllocationException {
        validateQuantity(quantity);
        if (quantity.compareTo(remainingDemand) > 0) {
            throw new InvalidAllocationException("Kuantitas melebihi kebutuhan tersisa penerima.");
        }
        remainingDemand = remainingDemand.subtract(quantity);
    }

    public void restoreDemand(BigDecimal quantity) {
        if (quantity == null || quantity.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Kuantitas pemulihan harus lebih besar dari nol.");
        }
        if (unit == Unit.PORTION && quantity.stripTrailingZeros().scale() > 0) {
            throw new IllegalArgumentException("Kuantitas PORTION harus berupa bilangan bulat.");
        }
        remainingDemand = remainingDemand.add(quantity);
    }
}
