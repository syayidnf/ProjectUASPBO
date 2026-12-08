package com.unsil.foodrescue.ui;

import com.unsil.foodrescue.exception.ExpiredFoodException;
import com.unsil.foodrescue.exception.InsufficientStockException;
import com.unsil.foodrescue.exception.InvalidAllocationException;
import com.unsil.foodrescue.model.*;
import com.unsil.foodrescue.service.FoodRescueService;
import com.unsil.foodrescue.service.DataStore;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Scanner;

public class ConsoleMenu {
    private final FoodRescueService service;
    private final DataStore storage;
    private final DistributionCenter center;
    private final Scanner input;

    public ConsoleMenu(FoodRescueService service, DataStore storage,
                       DistributionCenter center, Scanner input) {
        this.service = Objects.requireNonNull(service);
        this.storage = Objects.requireNonNull(storage);
        this.center = Objects.requireNonNull(center);
        this.input = Objects.requireNonNull(input);
    }

    public void run() {
        while (true) {
            printMenu();
            String choice = readLine("Pilihan: ");
            if (choice == null) {
                System.out.println("Input berakhir. Aplikasi ditutup.");
                return;
            }

            int selected;
            try {
                selected = Integer.parseInt(choice.strip());
            } catch (NumberFormatException ex) {
                System.out.println("Pilihan harus berupa nomor menu. Silakan coba lagi.");
                continue;
            }
            if (selected == 0) {
                System.out.println("Aplikasi ditutup.");
                return;
            }

            try {
                service.refreshEligibility();
                switch (selected) {
                    case 1 -> showStock();
                    case 2 -> registerDonor();
                    case 3 -> registerRecipient();
                    case 4 -> registerDonation();
                    case 5 -> allocate();
                    case 6 -> confirmReceipt();
                    case 7 -> cancelAllocation();
                    case 8 -> showImpact();
                    case 9 -> save();
                    default -> System.out.println("Pilihan tidak tersedia. Silakan coba lagi.");
                }
            } catch (ExpiredFoodException | InsufficientStockException
                     | InvalidAllocationException | IllegalArgumentException ex) {
                System.out.println("Operasi gagal: " + ex.getMessage());
            }
        }
    }

    private void printMenu() {
        System.out.println();
        System.out.println("=== FoodRescue ===");
        System.out.println("1. Lihat stok tersedia");
        System.out.println("2. Daftarkan donor");
        System.out.println("3. Daftarkan penerima");
        System.out.println("4. Catat donasi makanan");
        System.out.println("5. Buat alokasi distribusi");
        System.out.println("6. Konfirmasi penerimaan");
        System.out.println("7. Batalkan alokasi");
        System.out.println("8. Lihat laporan dampak");
        System.out.println("9. Simpan data");
        System.out.println("0. Keluar");
    }

    private void showStock() {
        var stock = service.findStock();
        if (stock.isEmpty()) {
            System.out.println("Tidak ada stok tersedia.");
            return;
        }
        for (FoodItem food : stock) {
            System.out.printf(Locale.ROOT, "%s - %s | Donor %s - %s | %s %s | aman sampai %s%n",
                    food.getId(), food.getName(), food.getDonor().getId(), food.getDonor().getName(),
                    food.getQuantity().toPlainString(),
                    food.getUnit(), food.safeUntil());
        }
    }

    private void registerDonor() throws InvalidAllocationException {
        String type = required("Tipe donor (HOTEL/RESTAURANT/SUPERMARKET): ");
        Donor donor = Donor.fromType(type, required("ID unik donor: "),
                required("Nama donor: "), required("Kontak donor (boleh kosong): "));
        service.registerDonor(donor);
        System.out.println("Donor " + named(donor.getId(), donor.getName()) + " berhasil didaftarkan.");
    }

    private void registerRecipient() throws InvalidAllocationException {
        String id = required("ID unik penerima: ");
        String name = required("Nama penerima: ");
        RecipientCategory category = parseEnum(RecipientCategory.class,
                required("Kategori (ORPHANAGE/LOW_INCOME_COMMUNITY/COMMUNITY_KITCHEN): "));
        int vulnerability = parseInteger(required("Level kerentanan (1-5): "), "Level kerentanan");
        int urgency = parseInteger(required("Level urgensi (1-5): "), "Level urgensi");
        Unit unit = parseEnum(Unit.class, required("Satuan (PORTION/KG): "));
        BigDecimal demand = parseDecimal(required("Kebutuhan: "), "Kebutuhan");
        EnumSet<StorageCondition> accepted = EnumSet.noneOf(StorageCondition.class);
        String conditions = required("Penyimpanan diterima, pisahkan dengan koma (AMBIENT/CHILLED): ");
        if (!conditions.isBlank()) {
            for (String condition : conditions.split(",")) {
                accepted.add(parseEnum(StorageCondition.class, condition));
            }
        }

        Recipient recipient = new Recipient(id, name, category, vulnerability,
                urgency, unit, demand, accepted);
        service.registerRecipient(recipient);
        System.out.println("Penerima " + named(recipient.getId(), recipient.getName())
                + " berhasil didaftarkan.");
    }

    private void registerDonation() throws ExpiredFoodException, InvalidAllocationException {
        String type = required("Tipe makanan (PREPARED_MEAL/PACKAGED_FOOD/FRESH_PRODUCE): ")
                .strip().toUpperCase(Locale.ROOT);
        String id = required("ID unik lot: ");
        String name = required("Nama makanan: ");
        System.out.println("Donor terdaftar:");
        center.donors().values().stream().sorted(java.util.Comparator.comparing(Donor::getId))
                .forEach(donor -> System.out.println("  " + named(donor.getId(), donor.getName())));
        String donorId = required("ID donor terdaftar: ");
        Donor donor = center.donors().get(donorId);
        if (donor == null) {
            throw new IllegalArgumentException("Donor tidak ditemukan: " + donorId);
        }
        Unit unit = parseEnum(Unit.class, required("Satuan (PORTION/KG): "));
        BigDecimal quantity = parseDecimal(required("Kuantitas: "), "Kuantitas");
        Instant expiry = parseInstant(required("Batas kedaluwarsa (ISO-8601): "), "Batas kedaluwarsa");
        StorageCondition condition = parseEnum(StorageCondition.class,
                required("Kondisi penyimpanan (AMBIENT/CHILLED): "));
        boolean verified = parseBoolean(required("Penyimpanan terverifikasi (true/false): "));
        FoodItem food = switch (type) {
            case "PREPARED_MEAL" -> new PreparedMeal(id, name, donor, unit, quantity,
                    expiry, condition, verified);
            case "PACKAGED_FOOD" -> new PackagedFood(id, name, donor, unit, quantity,
                    expiry, condition, verified);
            case "FRESH_PRODUCE" -> new FreshProduce(id, name, donor, unit, quantity,
                    expiry, condition, verified);
            default -> throw new IllegalArgumentException("Tipe makanan tidak dikenal: " + type);
        };
        service.registerDonation(food);
        System.out.println("Donasi " + named(food.getId(), food.getName()) + " dari donor "
                + named(donor.getId(), donor.getName()) + " berhasil dicatat.");
    }

    private void allocate() throws ExpiredFoodException, InsufficientStockException,
            InvalidAllocationException {
        String batchId = required("ID unik batch: ");
        System.out.println("Stok tersedia untuk distribusi:");
        showStock();
        String foodId = required("ID lot yang didistribusikan: ");
        Instant eta = parseInstant(required("ETA distribusi (ISO-8601): "), "ETA");
        DistributionBatch batch = service.allocate(batchId, foodId, eta);
        System.out.println("Batch " + batch.getId() + " dibuat:");
        for (AllocationItem item : batch.getItems()) {
            System.out.printf(Locale.ROOT, "  %s -> %s: %s %s (skor %.2f)%n",
                    named(item.getFood().getId(), item.getFood().getName()),
                    named(item.getRecipient().getId(), item.getRecipient().getName()),
                    item.getQuantity().toPlainString(), item.getFood().getUnit(), item.getScore());
        }
    }

    private void confirmReceipt() throws ExpiredFoodException, InvalidAllocationException {
        String batchId = required("ID batch yang diterima: ");
        service.confirmReceipt(batchId);
        System.out.println("Penerimaan batch " + batchId + " berhasil dikonfirmasi.");
    }

    private void cancelAllocation() throws InvalidAllocationException {
        String batchId = required("ID batch yang dibatalkan: ");
        service.cancelAllocation(batchId);
        System.out.println("Batch " + batchId + " berhasil dibatalkan.");
    }

    private void showImpact() {
        Map<Unit, BigDecimal> impact = service.impactReport();
        for (Unit unit : Unit.values()) {
            System.out.println(unit + ": " + impact.get(unit).toPlainString());
        }
    }

    private void save() {
        try {
            storage.save(center);
            System.out.println("Data berhasil disimpan.");
        } catch (IOException ex) {
            System.out.println("Gagal menyimpan data: " + ex.getMessage());
            System.out.println("State sesi tetap tersedia. Perbaiki masalah lalu pilih simpan kembali.");
        }
    }

    private String readLine(String prompt) {
        System.out.print(prompt);
        return input.hasNextLine() ? input.nextLine() : null;
    }

    private String required(String prompt) {
        String value = readLine(prompt);
        if (value == null) {
            throw new IllegalArgumentException("Input berakhir sebelum operasi selesai.");
        }
        return value.strip();
    }

    private static int parseInteger(String value, String field) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(field + " harus berupa bilangan bulat.");
        }
    }

    private static BigDecimal parseDecimal(String value, String field) {
        try {
            return new BigDecimal(value);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(field + " harus berupa angka desimal.");
        }
    }

    private static Instant parseInstant(String value, String field) {
        try {
            return Instant.parse(value);
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException(field + " harus memakai format ISO-8601.");
        }
    }

    private static boolean parseBoolean(String value) {
        if ("true".equalsIgnoreCase(value)) {
            return true;
        }
        if ("false".equalsIgnoreCase(value)) {
            return false;
        }
        throw new IllegalArgumentException("Masukkan true atau false.");
    }

    private static String named(String id, String name) {
        return id + " - " + name;
    }

    private static <E extends Enum<E>> E parseEnum(Class<E> type, String value) {
        try {
            return Enum.valueOf(type, value.strip().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Nilai tidak valid untuk " + type.getSimpleName() + ": " + value);
        }
    }
}
