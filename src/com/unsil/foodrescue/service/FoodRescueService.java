package com.unsil.foodrescue.service;

import com.unsil.foodrescue.exception.ExpiredFoodException;
import com.unsil.foodrescue.exception.InsufficientStockException;
import com.unsil.foodrescue.exception.InvalidAllocationException;
import com.unsil.foodrescue.model.*;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.*;

public class FoodRescueService {
    private static final BigDecimal MAX_PORTIONS = new BigDecimal("200");
    private static final BigDecimal MAX_KG = new BigDecimal("100");
    private final DistributionCenter center;
    private final PriorityCalculator calculator;
    private final Clock clock;

    public FoodRescueService(DistributionCenter center, PriorityCalculator calculator, Clock clock) {
        this.center = Objects.requireNonNull(center);
        this.calculator = Objects.requireNonNull(calculator);
        this.clock = Objects.requireNonNull(clock);
    }

    public void registerDonor(Donor donor) throws InvalidAllocationException {
        center.addDonor(donor);
    }

    public void registerRecipient(Recipient recipient) throws InvalidAllocationException {
        if (!recipient.getUnit().accepts(recipient.getRemainingDemand())) {
            throw new InvalidAllocationException("Kebutuhan penerima tidak sesuai satuan.");
        }
        center.addRecipient(recipient);
    }

    public void registerDonation(FoodItem food) throws ExpiredFoodException, InvalidAllocationException {
        if (center.donors().get(food.getDonor().getId()) != food.getDonor()) {
            throw new InvalidAllocationException("Gunakan donor yang sudah terdaftar.");
        }
        if (center.inventory().containsKey(food.getId())) {
            throw new InvalidAllocationException("ID lot duplikat: " + food.getId());
        }
        Instant now = clock.instant();
        try {
            validateDonation(food, now);
        } catch (ExpiredFoodException ex) {
            if (food.getStatus() == FoodStatus.AVAILABLE) {
                food.setStatus(FoodStatus.EXPIRED);
            }
            if (food.getStatus() == FoodStatus.EXPIRED) {
                center.addFoodItem(food);
            }
            throw ex;
        } catch (InvalidAllocationException ex) {
            if (food.getStatus() == FoodStatus.REJECTED) {
                center.addFoodItem(food);
            }
            throw ex;
        }
        if (food.getStatus() != FoodStatus.AVAILABLE || food.getQuantity().signum() <= 0) {
            throw new InvalidAllocationException("Lot baru harus memiliki stok tersedia.");
        }
        Unit unit = food.getUnit();
        BigDecimal occupied = BigDecimal.ZERO;
        for (FoodItem existing : center.inventory().values()) {
            if (existing.getUnit() == unit && existing.canDistributeAt(now)) {
                occupied = occupied.add(existing.getQuantity());
            }
        }
        for (DistributionBatch batch : center.batches().values()) {
            if (batch.getStatus() == BatchStatus.PLANNED) {
                for (AllocationItem item : batch.getItems()) {
                    FoodItem reserved = item.getFood();
                    if (reserved.getUnit() == unit && now.isBefore(reserved.safeUntil())) {
                        occupied = occupied.add(item.getQuantity());
                    }
                }
            }
        }
        BigDecimal limit = unit == Unit.PORTION ? MAX_PORTIONS : MAX_KG;
        if (occupied.add(food.getQuantity()).compareTo(limit) > 0) {
            throw new InvalidAllocationException("Kapasitas stok " + unit + " terlampaui.");
        }
        center.addFoodItem(food);
    }

    public void validateDonation(FoodItem food, Instant eta)
            throws ExpiredFoodException, InvalidAllocationException {
        if (food == null || eta == null) {
            throw new InvalidAllocationException("Lot dan waktu pemeriksaan wajib diisi.");
        }
        if (!food.isStorageVerified() || food.getStatus() == FoodStatus.REJECTED) {
            throw new InvalidAllocationException("Penyimpanan lot ditolak atau belum terverifikasi.");
        }
        if (food.getStatus() == FoodStatus.EXPIRED || !eta.isBefore(food.safeUntil())) {
            throw new ExpiredFoodException("Lot " + food.getId() + " melewati batas " + food.safeUntil());
        }
    }

    public List<FoodItem> findStock() {
        Instant now = clock.instant();
        return center.inventory().values().stream().filter(food -> food.canDistributeAt(now))
                .sorted(Comparator.comparing(FoodItem::safeUntil).thenComparing(FoodItem::getId))
                .toList();
    }

    public List<FoodItem> findStock(Unit unit) {
        return findStock().stream().filter(food -> food.getUnit() == unit).toList();
    }

    public void refreshEligibility() {
        Instant now = clock.instant();
        for (FoodItem food : center.inventory().values()) {
            if (food.getStatus() != FoodStatus.REJECTED && !now.isBefore(food.safeUntil())) {
                food.setStatus(FoodStatus.EXPIRED);
            }
        }
        for (DistributionBatch batch : center.batches().values()) {
            if (batch.getStatus() == BatchStatus.PLANNED && batch.getItems().stream().anyMatch(item ->
                    item.getFood().getStatus() == FoodStatus.EXPIRED
                    || item.getFood().getStatus() == FoodStatus.REJECTED)) {
                try {
                    cancel(batch, now);
                } catch (InvalidAllocationException ex) {
                    throw new IllegalStateException("Status batch berubah saat penyegaran.", ex);
                }
            }
        }
    }

    public DistributionBatch allocate(String batchId, String foodId, Instant eta)
            throws ExpiredFoodException, InsufficientStockException, InvalidAllocationException {
        Instant now = clock.instant();
        if (batchId == null || batchId.isBlank() || eta == null || eta.isBefore(now)) {
            throw new InvalidAllocationException("ID batch dan ETA pada atau setelah waktu saat ini wajib diisi.");
        }
        DistributionBatch batch = new DistributionBatch(batchId, eta);
        if (center.batches().containsKey(batch.getId())) {
            throw new InvalidAllocationException("ID batch duplikat: " + batch.getId());
        }
        FoodItem food = foodId == null ? null : center.inventory().get(foodId);
        validateDonation(food, eta);
        if (food.getQuantity().signum() <= 0 || food.getStatus() != FoodStatus.AVAILABLE) {
            throw new InsufficientStockException("Stok lot " + foodId + " habis.");
        }

        var candidates = calculator.rank(food, center.recipients().values(), now, eta);
        BigDecimal remaining = food.getQuantity();
        while (remaining.signum() > 0 && !candidates.isEmpty()) {
            var candidate = candidates.poll();
            BigDecimal quantity = remaining.min(candidate.recipient().getRemainingDemand());
            batch.addItem(food, candidate.recipient(), quantity, candidate.score());
            remaining = remaining.subtract(quantity);
        }
        if (batch.getItems().isEmpty()) {
            throw new InvalidAllocationException("Tidak ada penerima yang cocok.");
        }

        // Rencana telah memeriksa lot, saldo, satuan, kecocokan dan keunikan ID.
        food.reserve(food.getQuantity().subtract(remaining));
        for (AllocationItem item : batch.getItems()) {
            item.getRecipient().reserveDemand(item.getQuantity());
        }
        center.addDistributionBatch(batch);
        return batch;
    }

    public void confirmReceipt(String batchId) throws ExpiredFoodException, InvalidAllocationException {
        DistributionBatch batch = plannedBatch(batchId);
        Instant now = clock.instant();
        for (AllocationItem item : batch.getItems()) {
            try {
                validateDonation(item.getFood(), now);
            } catch (ExpiredFoodException | InvalidAllocationException ex) {
                cancel(batch, now);
                throw ex;
            }
        }
        batch.confirm(now);
    }

    public void cancelAllocation(String batchId) throws InvalidAllocationException {
        cancel(plannedBatch(batchId), clock.instant());
    }

    private DistributionBatch plannedBatch(String id) throws InvalidAllocationException {
        DistributionBatch batch = id == null ? null : center.batches().get(id);
        if (batch == null || batch.getStatus() != BatchStatus.PLANNED) {
            throw new InvalidAllocationException("Batch PLANNED tidak ditemukan: " + id);
        }
        return batch;
    }

    private void cancel(DistributionBatch batch, Instant now) throws InvalidAllocationException {
        batch.cancel();
        for (AllocationItem item : batch.getItems()) {
            item.getFood().restore(item.getQuantity(), now);
            item.getRecipient().restoreDemand(item.getQuantity());
        }
    }

    public Map<Unit, BigDecimal> impactReport() {
        Map<Unit, BigDecimal> impact = new EnumMap<>(Unit.class);
        for (Unit unit : Unit.values()) {
            impact.put(unit, BigDecimal.ZERO);
        }
        for (DistributionBatch batch : center.batches().values()) {
            if (batch.getStatus() == BatchStatus.RECEIVED) {
                for (AllocationItem item : batch.getItems()) {
                    impact.merge(item.getFood().getUnit(), item.getQuantity(), BigDecimal::add);
                }
            }
        }
        return Map.copyOf(impact);
    }
}
