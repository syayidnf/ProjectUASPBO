package com.unsil.foodrescue.service;

import java.time.*;
import java.util.*;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.io.IOException;
import com.unsil.foodrescue.model.*;
import com.unsil.foodrescue.exception.*;
import com.unsil.foodrescue.ui.*;

public class FoodRescueService {
    private DistributionCenter center;
    private PriorityCalculator calculator;
    private Clock clock;
    private static final BigDecimal MAX_PORTIONS = new BigDecimal("200");
    private static final BigDecimal MAX_KG = new BigDecimal("100");

    public FoodRescueService(DistributionCenter center, PriorityCalculator calculator, Clock clock) {
        // TODO [STEP 6.1]: Simpan dependensi dan gunakan Clock untuk semua pengambilan waktu.
    }

    public void registerDonor(Donor donor) throws InvalidAllocationException {
        // TODO [STEP 6.1]: Delegasikan tambah donor dan tolak ID duplikat.
    }

    public void registerRecipient(Recipient recipient) throws InvalidAllocationException {
        // TODO [STEP 6.1]: Delegasikan tambah penerima dan tolak ID duplikat.
    }

    public void registerDonation(FoodItem food) throws ExpiredFoodException, InvalidAllocationException {
        // TODO [STEP 6.1]: Cek donor, ID, stok per satuan, kondisi dan batas waktu. Simpan penolakan kelayakan tanpa stok aktif.
    }

    public void validateDonation(FoodItem food, Instant eta) throws ExpiredFoodException, InvalidAllocationException {
        // TODO [STEP 6.1]: Tolak ETA >= safeUntil dan penyimpanan tidak terverifikasi.
    }

    public List<FoodItem> findStock() {
        // TODO [STEP 6.1]: Urutkan stok AVAILABLE berdasarkan batas aman dan ID.
        return List.of();
    }

    public List<FoodItem> findStock(Unit unit) {
        // TODO [STEP 6.1]: Filter hasil findStock berdasarkan unit.
        return List.of();
    }

    public void refreshEligibility() {
        // TODO [STEP 6.1]: Tandai lot lewat batas dan batalkan batch yang tidak lagi layak.
    }

    public DistributionBatch allocate(String batchId, String foodId, Instant eta) throws ExpiredFoodException, InsufficientStockException, InvalidAllocationException {
        // TODO [STEP 6.1]: Susun rencana satu lot dan beberapa penerima. Validasi seluruh rencana sebelum mutasi.
        return null;
    }

    public void confirmReceipt(String batchId) throws ExpiredFoodException, InvalidAllocationException {
        // TODO [STEP 6.1]: Validasi PLANNED dan bandingkan waktu aktual dengan safeUntil. Batalkan bila terlalu lambat.
    }

    public void cancelAllocation(String batchId) throws InvalidAllocationException {
        // TODO [STEP 6.1]: Pulihkan demand dan stok tepat sekali, pertahankan status kedaluwarsa.
    }

    public Map<Unit, BigDecimal> impactReport() {
        // TODO [STEP 6.1]: Jumlahkan kuantitas dari batch RECEIVED berdasarkan satuan.
        return Map.of();
    }
}
