package com.unsil.foodrescue;

import com.unsil.foodrescue.exception.ExpiredFoodException;
import com.unsil.foodrescue.exception.InvalidAllocationException;
import com.unsil.foodrescue.model.*;
import com.unsil.foodrescue.service.DatabaseService;
import com.unsil.foodrescue.service.FoodRescueService;
import com.unsil.foodrescue.service.PriorityCalculator;
import com.unsil.foodrescue.ui.ConsoleMenu;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Scanner;

public class TestRunner {
    private static final Instant NOW = Instant.parse("2026-12-05T01:00:00Z");
    private static final Instant SAFE_UNTIL = Instant.parse("2026-12-05T05:00:00Z");
    private static int passed;
    private static int failed;

    public static void main(String[] args) {
        System.out.println("Tanggal pengujian: " + LocalDate.now());
        System.out.println("Lingkungan: Java " + System.getProperty("java.version")
                + ", " + System.getProperty("os.name") + " " + System.getProperty("os.version"));
        run("T01 Registrasi dan donasi valid", TestRunner::test01);
        run("T02 Identitas duplikat", TestRunner::test02);
        run("T03 Batas persis", TestRunner::test03);
        run("T04 Penyimpanan tidak terverifikasi", TestRunner::test04);
        run("T05 Kuantitas nol atau pecahan porsi", TestRunner::test05);
        run("T06 Kapasitas unit terlampaui", TestRunner::test06);
        run("T07 Prioritas deterministik", TestRunner::test07);
        run("T08 Alokasi parsial", TestRunner::test08);
        run("T09 Satuan tidak cocok", TestRunner::test09);
        run("T10 Konfirmasi dan pengulangan", TestRunner::test10);
        run("T11 Pembatalan karena terlambat", TestRunner::test11);
        run("T12 Simpan dan muat ulang SQLite", TestRunner::test12);
        run("T13 Input CLI dan simpan setelah salah input", TestRunner::test13);
        run("T14 ID dan nama pada alur CLI", TestRunner::test14);
        System.out.printf("Ringkasan: %d lulus, %d gagal.%n", passed, failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void test01() throws Exception {
        Fixture fixture = fixture();
        FoodItem food = meal(fixture, "F01", "40", true);
        fixture.service.registerDonation(food);

        check(food.getStatus() == FoodStatus.AVAILABLE, "F01 harus AVAILABLE.");
        amount("40", food.getQuantity(), "Stok F01");
        check(fixture.service.findStock().contains(food), "F01 harus tampil pada stok aktif.");
    }

    private static void test02() throws Exception {
        Fixture fixture = fixture();
        Donor original = fixture.donor;
        expect(InvalidAllocationException.class,
                () -> fixture.service.registerDonor(new HotelDonor("D01", "Nama berbeda")));

        check(fixture.center.donors().get("D01") == original, "Donor pertama harus tetap tersimpan.");
        check("Donor Uji".equals(fixture.center.donors().get("D01").getName()),
                "Nama donor pertama tidak boleh berubah.");
    }

    private static void test03() throws Exception {
        Fixture fixture = fixture();
        FoodItem food = meal(fixture, "F01", "40", true);
        expect(ExpiredFoodException.class,
                () -> fixture.service.validateDonation(food, SAFE_UNTIL));

        check(fixture.service.findStock().isEmpty(), "Lot kedaluwarsa tidak boleh menjadi stok aktif.");
        check(fixture.center.inventory().isEmpty(), "Validasi batas tidak boleh memasukkan lot ke persediaan.");
    }

    private static void test04() throws Exception {
        Fixture fixture = fixture();
        FoodItem food = meal(fixture, "F01", "40", false);
        expect(InvalidAllocationException.class, () -> fixture.service.registerDonation(food));

        check(food.getStatus() == FoodStatus.REJECTED, "Lot tanpa verifikasi harus REJECTED.");
        check(fixture.service.findStock().isEmpty(), "Lot REJECTED tidak boleh tampil pada stok aktif.");
    }

    private static void test05() throws Exception {
        Fixture fixture = fixture();
        expect(IllegalArgumentException.class,
                () -> meal(fixture, "F00", "0", true));
        expect(IllegalArgumentException.class,
                () -> meal(fixture, "F15", "1.5", true));

        check(fixture.center.inventory().isEmpty(), "Input kuantitas tidak valid tidak boleh mengubah persediaan.");
    }

    private static void test06() throws Exception {
        Fixture fixture = fixture();
        FoodItem first = meal(fixture, "F01", "190", true);
        fixture.service.registerDonation(first);
        FoodItem overflow = meal(fixture, "F02", "11", true);
        expect(InvalidAllocationException.class, () -> fixture.service.registerDonation(overflow));

        amount("190", first.getQuantity(), "Stok setelah penolakan kapasitas");
        check(!fixture.center.inventory().containsKey("F02"), "Donasi yang melampaui kapasitas tidak boleh disimpan.");
    }

    private static void test07() throws Exception {
        Fixture fixture = fixture();
        FoodItem food = meal(fixture, "F01", "40", true);
        Recipient r01 = recipient("R01", "30", Unit.PORTION, 5, 5, StorageCondition.CHILLED);
        Recipient r02 = recipient("R02", "50", Unit.PORTION, 3, 4, StorageCondition.CHILLED);
        PriorityCalculator calculator = new PriorityCalculator();
        var ranked = calculator.rank(food, List.of(r02, r01), NOW,
                Instant.parse("2026-12-05T03:00:00Z"));
        check("R01".equals(ranked.poll().recipient().getId()), "R01 harus mendahului R02.");

        Recipient laterId = recipient("R09", "30", Unit.PORTION, 4, 4, StorageCondition.CHILLED);
        Recipient earlierId = recipient("R01", "30", Unit.PORTION, 4, 4, StorageCondition.CHILLED);
        var tied = calculator.rank(food, List.of(laterId, earlierId), NOW,
                Instant.parse("2026-12-05T03:00:00Z"));
        check("R01".equals(tied.poll().recipient().getId()), "Skor identik harus diurutkan dengan ID terkecil.");
    }

    private static void test08() throws Exception {
        Fixture fixture = fixture();
        FoodItem food = meal(fixture, "F01", "40", true);
        fixture.service.registerDonation(food);
        Recipient r01 = recipient("R01", "30", Unit.PORTION, 5, 5, StorageCondition.CHILLED);
        Recipient r02 = recipient("R02", "50", Unit.PORTION, 3, 4, StorageCondition.CHILLED);
        fixture.service.registerRecipient(r01);
        fixture.service.registerRecipient(r02);

        DistributionBatch batch = fixture.service.allocate("B01", "F01",
                Instant.parse("2026-12-05T03:00:00Z"));
        check(batch.getItems().size() == 2, "Batch harus memiliki dua rincian.");
        check("R01".equals(batch.getItems().get(0).getRecipient().getId()), "R01 harus dialokasikan lebih dulu.");
        amount("30", batch.getItems().get(0).getQuantity(), "Alokasi R01");
        amount("10", batch.getItems().get(1).getQuantity(), "Alokasi R02");
        amount("0", food.getQuantity(), "Stok F01 setelah reservasi");
        amount("0", r01.getRemainingDemand(), "Kebutuhan tersisa R01");
        amount("40", r02.getRemainingDemand(), "Kebutuhan tersisa R02");
    }

    private static void test09() throws Exception {
        Fixture fixture = fixture();
        FoodItem food = meal(fixture, "F01", "40", true);
        fixture.service.registerDonation(food);
        Recipient r03 = recipient("R03", "20", Unit.KG, 4, 4, StorageCondition.AMBIENT);
        fixture.service.registerRecipient(r03);

        expect(InvalidAllocationException.class,
                () -> fixture.service.allocate("B01", "F01", Instant.parse("2026-12-05T03:00:00Z")));
        amount("40", food.getQuantity(), "Stok setelah alokasi gagal");
        amount("20", r03.getRemainingDemand(), "Kebutuhan R03 setelah alokasi gagal");
        check(fixture.center.batches().isEmpty(), "Batch gagal tidak boleh terbentuk.");
    }

    private static void test10() throws Exception {
        Fixture fixture = fixtureWithAllocation();
        fixture.service.confirmReceipt("B01");
        expect(InvalidAllocationException.class, () -> fixture.service.confirmReceipt("B01"));

        check(fixture.center.batches().get("B01").getStatus() == BatchStatus.RECEIVED,
                "Batch harus tetap RECEIVED setelah pengulangan ditolak.");
        amount("40", fixture.service.impactReport().get(Unit.PORTION), "Dampak PORTION");
        amount("0", fixture.service.impactReport().get(Unit.KG), "Dampak KG");
    }

    private static void test11() throws Exception {
        Fixture fixture = fixtureWithAllocation();
        fixture.clock.setInstant(SAFE_UNTIL);
        expect(ExpiredFoodException.class, () -> fixture.service.confirmReceipt("B01"));

        DistributionBatch batch = fixture.center.batches().get("B01");
        check(batch.getStatus() == BatchStatus.CANCELLED, "Batch terlambat harus CANCELLED.");
        check(fixture.center.inventory().get("F01").getStatus() == FoodStatus.EXPIRED,
                "Lot yang melewati batas harus EXPIRED.");
        amount("40", fixture.center.inventory().get("F01").getQuantity(), "Stok setelah pembatalan");
        amount("30", fixture.center.recipients().get("R01").getRemainingDemand(),
                "Kebutuhan R01 setelah pemulihan");
        amount("50", fixture.center.recipients().get("R02").getRemainingDemand(),
                "Kebutuhan R02 setelah pemulihan");
        amount("0", fixture.service.impactReport().get(Unit.PORTION), "Dampak batch batal");
    }

    private static void test12() throws Exception {
        Fixture fixture = fixtureWithAllocation();
        fixture.service.confirmReceipt("B01");
        fixture.service.registerDonation(new FreshProduce("F02", "Sayur", fixture.donor, Unit.KG,
                new BigDecimal("1.234"), Instant.parse("2026-12-05T07:00:00Z"),
                StorageCondition.AMBIENT, true));
        fixture.service.registerRecipient(
                recipient("R03", "2.345", Unit.KG, 4, 4, StorageCondition.AMBIENT));
        Path root = Files.createTempDirectory("foodrescue-test-");
        Path databasePath = root.resolve("foodrescue.db");
        try {
            DatabaseService storage = new DatabaseService(databasePath);
            storage.save(fixture.center);
            DistributionCenter restored = storage.load();
            FoodRescueService restoredService = new FoodRescueService(restored,
                    new PriorityCalculator(), Clock.fixed(NOW, ZoneOffset.UTC));

            check(restored.batches().get("B01").getStatus() == BatchStatus.RECEIVED,
                    "Status RECEIVED harus bertahan setelah restart.");
            amount("0", restored.inventory().get("F01").getQuantity(), "Stok setelah restart");
            amount("0", restored.recipients().get("R01").getRemainingDemand(),
                    "Kebutuhan R01 setelah restart");
            amount("1.234", restored.inventory().get("F02").getQuantity(),
                    "Kuantitas desimal setelah restart");
            amount("2.345", restored.recipients().get("R03").getRemainingDemand(),
                    "Kebutuhan desimal setelah restart");
            amount("40", restoredService.impactReport().get(Unit.PORTION), "Dampak setelah restart");

            try (var conn = DriverManager.getConnection("jdbc:sqlite:" + databasePath.toAbsolutePath())) {
                try (var stmt = conn.createStatement()) {
                    stmt.execute("PRAGMA foreign_keys = ON");
                }
                try (var ps = conn.prepareStatement(
                        "UPDATE allocations SET recipient_id = ? WHERE recipient_id = ?")) {
                    ps.setString(1, "R99");
                    ps.setString(2, "R01");
                    expect(SQLException.class, ps::executeUpdate);
                }
            }
            amount("40", new FoodRescueService(storage.load(), new PriorityCalculator(),
                    Clock.fixed(NOW, ZoneOffset.UTC)).impactReport().get(Unit.PORTION),
                    "Data tetap utuh setelah penolakan foreign key");
        } finally {
            deleteTree(root);
        }
    }

    private static void test13() throws Exception {
        Fixture fixture = fixture();
        Path root = Files.createTempDirectory("foodrescue-cli-test-");
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        PrintStream originalOut = System.out;
        try {
            DatabaseService storage = new DatabaseService(root.resolve("foodrescue.db"));
            try (PrintStream capture = new PrintStream(output, true, StandardCharsets.UTF_8);
                 Scanner input = new Scanner("teks\n99\n9\n0\n")) {
                System.setOut(capture);
                new ConsoleMenu(fixture.service, storage, fixture.center, input).run();
            } finally {
                System.setOut(originalOut);
            }

            String transcript = output.toString(StandardCharsets.UTF_8);
            check(transcript.contains("Pilihan harus berupa nomor menu"),
                    "CLI harus melaporkan pilihan nonnumerik.");
            check(transcript.contains("Pilihan tidak tersedia"),
                    "CLI harus menolak nomor menu yang tidak tersedia.");
            check(transcript.contains("Data berhasil disimpan."),
                    "CLI harus dapat menyimpan setelah input yang salah.");
            check(storage.load().donors().containsKey("D01"),
                    "Data harus tetap dapat dimuat setelah simulasi restart.");
        } finally {
            System.setOut(originalOut);
            deleteTree(root);
        }
    }

    private static void test14() throws Exception {
        Fixture fixture = fixture();
        Path root = Files.createTempDirectory("foodrescue-cli-names-test-");
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        PrintStream originalOut = System.out;
        String inputScript = """
                2
                RESTAURANT
                D02
                Donor Baru
                Kontak Baru
                3
                R01
                Penerima Uji
                ORPHANAGE
                4
                4
                PORTION
                20
                CHILLED
                4
                PREPARED_MEAL
                F01
                Nasi Uji
                D02
                PORTION
                20
                2026-12-05T07:00:00Z
                CHILLED
                true
                5
                B01
                F01
                2026-12-05T03:00:00Z
                0
                """;
        try {
            DatabaseService storage = new DatabaseService(root.resolve("foodrescue.db"));
            try (PrintStream capture = new PrintStream(output, true, StandardCharsets.UTF_8);
                 Scanner input = new Scanner(inputScript)) {
                System.setOut(capture);
                new ConsoleMenu(fixture.service, storage, fixture.center, input).run();
            } finally {
                System.setOut(originalOut);
            }

            String transcript = output.toString(StandardCharsets.UTF_8);
            check(transcript.contains("Donor D02 - Donor Baru berhasil didaftarkan."),
                    "Pendaftaran donor harus menampilkan ID dan nama.");
            check(transcript.contains("Penerima R01 - Penerima Uji berhasil didaftarkan."),
                    "Pendaftaran penerima harus menampilkan ID dan nama.");
            check(transcript.contains("Donasi F01 - Nasi Uji dari donor D02 - Donor Baru"),
                    "Pencatatan donasi harus menampilkan identitas donor dan makanan.");
            check(transcript.contains("F01 - Nasi Uji -> R01 - Penerima Uji"),
                    "Distribusi harus menampilkan ID lot, makanan, ID penerima, dan nama.");
        } finally {
            System.setOut(originalOut);
            deleteTree(root);
        }
    }

    private static Fixture fixture() throws Exception {
        DistributionCenter center = new DistributionCenter();
        Donor donor = new HotelDonor("D01", "Donor Uji");
        center.addDonor(donor);
        MutableClock clock = new MutableClock(NOW);
        FoodRescueService service = new FoodRescueService(center, new PriorityCalculator(), clock);
        return new Fixture(center, donor, service, clock);
    }

    private static Fixture fixtureWithAllocation() throws Exception {
        Fixture fixture = fixture();
        fixture.service.registerDonation(meal(fixture, "F01", "40", true));
        fixture.service.registerRecipient(
                recipient("R01", "30", Unit.PORTION, 5, 5, StorageCondition.CHILLED));
        fixture.service.registerRecipient(
                recipient("R02", "50", Unit.PORTION, 3, 4, StorageCondition.CHILLED));
        fixture.service.allocate("B01", "F01", Instant.parse("2026-12-05T03:00:00Z"));
        return fixture;
    }

    private static FoodItem meal(Fixture fixture, String id, String quantity, boolean verified) {
        return new PreparedMeal(id, "Nasi Kotak", fixture.donor, Unit.PORTION,
                new BigDecimal(quantity), Instant.parse("2026-12-05T07:00:00Z"),
                StorageCondition.CHILLED, verified);
    }

    private static Recipient recipient(String id, String demand, Unit unit,
                                       int vulnerability, int urgency, StorageCondition condition) {
        return new Recipient(id, "Penerima " + id, RecipientCategory.ORPHANAGE,
                vulnerability, urgency, unit, new BigDecimal(demand), EnumSet.of(condition));
    }

    private static void run(String name, TestCase test) {
        try {
            test.execute();
            passed++;
            System.out.println(name + " - LULUS");
        } catch (Throwable ex) {
            failed++;
            System.out.println(name + " - GAGAL: " + ex.getMessage());
            ex.printStackTrace(System.out);
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void amount(String expected, BigDecimal actual, String label) {
        check(actual != null && new BigDecimal(expected).compareTo(actual) == 0,
                label + " seharusnya " + expected + ", aktual " + actual);
    }

    private static <T extends Exception> T expect(Class<T> expected, TestAction action) throws Exception {
        try {
            action.execute();
        } catch (Exception ex) {
            if (expected.isInstance(ex)) {
                return expected.cast(ex);
            }
            throw new AssertionError("Mengharapkan " + expected.getSimpleName()
                    + ", menerima " + ex.getClass().getSimpleName(), ex);
        }
        throw new AssertionError("Mengharapkan " + expected.getSimpleName() + ", tetapi tidak ada exception.");
    }

    private static void deleteTree(Path root) throws IOException {
        try (var paths = Files.walk(root)) {
            for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) {
                Files.deleteIfExists(path);
            }
        }
    }

    @FunctionalInterface
    private interface TestCase {
        void execute() throws Exception;
    }

    @FunctionalInterface
    private interface TestAction {
        void execute() throws Exception;
    }

    private record Fixture(DistributionCenter center, Donor donor,
                           FoodRescueService service, MutableClock clock) {}

    private static final class MutableClock extends Clock {
        private Instant instant;

        private MutableClock(Instant instant) {
            this.instant = instant;
        }

        private void setInstant(Instant instant) {
            this.instant = instant;
        }

        @Override
        public Instant instant() {
            return instant;
        }

        @Override
        public ZoneOffset getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zone) {
            if (!ZoneOffset.UTC.equals(zone)) {
                throw new IllegalArgumentException("Fixture pengujian hanya mendukung UTC.");
            }
            return this;
        }
    }
}
