package com.unsil.foodrescue.service;

import com.unsil.foodrescue.exception.InvalidAllocationException;
import com.unsil.foodrescue.model.*;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.*;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.stream.Collectors;

public class DatabaseService implements DataStore {
    private static final Path DEFAULT_PATH = Path.of("data", "foodrescue.db");

    private final Path databasePath;

    public DatabaseService() {
        this(Path.of(System.getenv().getOrDefault("FOODRESCUE_DB_PATH", DEFAULT_PATH.toString())));
    }

    public DatabaseService(Path databasePath) {
        this.databasePath = Objects.requireNonNull(databasePath, "Path database wajib diisi.")
                .toAbsolutePath();
    }

    private Connection connect() throws SQLException, IOException {
        try {
            Class.forName("org.sqlite.JDBC");
        } catch (ClassNotFoundException ex) {
            throw new SQLException(
                    "Driver SQLite JDBC tidak ditemukan. Pastikan sqlite-jdbc-*.jar ada di folder lib/.", ex);
        }
        Path parent = databasePath.getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Connection conn = DriverManager.getConnection("jdbc:sqlite:" + databasePath);
        try (Statement stmt = conn.createStatement()) {
            stmt.execute("PRAGMA foreign_keys = ON");
        } catch (SQLException ex) {
            try {
                conn.close();
            } catch (SQLException closeError) {
                ex.addSuppressed(closeError);
            }
            throw ex;
        }
        return conn;
    }

    private void ensureSchema(Connection conn) throws SQLException {
        try (Statement stmt = conn.createStatement()) {
            stmt.executeUpdate("""
                CREATE TABLE IF NOT EXISTS donors (
                    id TEXT PRIMARY KEY,
                    type TEXT NOT NULL,
                    name TEXT NOT NULL,
                    contact TEXT NOT NULL DEFAULT ''
                )
                """);
            stmt.executeUpdate("""
                CREATE TABLE IF NOT EXISTS recipients (
                    id TEXT PRIMARY KEY,
                    name TEXT NOT NULL,
                    category TEXT NOT NULL,
                    vulnerability INTEGER NOT NULL,
                    urgency INTEGER NOT NULL,
                    unit TEXT NOT NULL,
                    remaining_demand TEXT NOT NULL,
                    accepted_storage TEXT NOT NULL
                )
                """);
            stmt.executeUpdate("""
                CREATE TABLE IF NOT EXISTS food_inventory (
                    id TEXT PRIMARY KEY,
                    type TEXT NOT NULL,
                    name TEXT NOT NULL,
                    donor_id TEXT NOT NULL,
                    unit TEXT NOT NULL,
                    quantity TEXT NOT NULL,
                    declared_expiry TEXT NOT NULL,
                    storage TEXT NOT NULL,
                    storage_verified INTEGER NOT NULL CHECK (storage_verified IN (0, 1)),
                    status TEXT NOT NULL,
                    CONSTRAINT fk_food_donor FOREIGN KEY (donor_id) REFERENCES donors(id)
                )
                """);
            stmt.executeUpdate("""
                CREATE TABLE IF NOT EXISTS batches (
                    id TEXT PRIMARY KEY,
                    eta TEXT NOT NULL,
                    status TEXT NOT NULL,
                    received_at TEXT NULL
                )
                """);
            stmt.executeUpdate("""
                CREATE TABLE IF NOT EXISTS allocations (
                    batch_id TEXT NOT NULL,
                    food_id TEXT NOT NULL,
                    recipient_id TEXT NOT NULL,
                    quantity TEXT NOT NULL,
                    score REAL NOT NULL,
                    PRIMARY KEY (batch_id, food_id, recipient_id),
                    CONSTRAINT fk_alloc_batch FOREIGN KEY (batch_id) REFERENCES batches(id),
                    CONSTRAINT fk_alloc_food FOREIGN KEY (food_id) REFERENCES food_inventory(id),
                    CONSTRAINT fk_alloc_recipient FOREIGN KEY (recipient_id) REFERENCES recipients(id)
                )
                """);
        }
    }

    @Override
    public DistributionCenter load() throws IOException {
        DistributionCenter center = new DistributionCenter();
        Map<String, Donor> donors = new HashMap<>();
        Map<String, Recipient> recipients = new HashMap<>();
        Map<String, FoodItem> foods = new HashMap<>();
        Map<String, DistributionBatch> batches = new LinkedHashMap<>();
        List<BatchRecord> batchRecords = new ArrayList<>();

        try (Connection conn = connect()) {
            ensureSchema(conn);

            // 1. Load donors
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT id, type, name, contact FROM donors ORDER BY id");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Donor donor = Donor.fromType(
                            rs.getString("type"),
                            rs.getString("id"),
                            rs.getString("name"),
                            rs.getString("contact")
                    );
                    center.addDonor(donor);
                    donors.put(donor.getId(), donor);
                }
            }

            // 2. Load recipients
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT id, name, category, vulnerability, urgency, unit, remaining_demand, accepted_storage FROM recipients ORDER BY id");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Set<StorageCondition> conditions = EnumSet.noneOf(StorageCondition.class);
                    String rawStorage = rs.getString("accepted_storage");
                    if (rawStorage != null && !rawStorage.isEmpty()) {
                        for (String cond : rawStorage.split("\\|", -1)) {
                            conditions.add(StorageCondition.valueOf(cond));
                        }
                    }
                    Recipient recipient = new Recipient(
                            rs.getString("id"),
                            rs.getString("name"),
                            RecipientCategory.valueOf(rs.getString("category")),
                            rs.getInt("vulnerability"),
                            rs.getInt("urgency"),
                            Unit.valueOf(rs.getString("unit")),
                            new BigDecimal(rs.getString("remaining_demand")),
                            conditions
                    );
                    center.addRecipient(recipient);
                    recipients.put(recipient.getId(), recipient);
                }
            }

            // 3. Load food_inventory
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT id, type, name, donor_id, unit, quantity, declared_expiry, storage, storage_verified, status FROM food_inventory ORDER BY id");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String donorId = rs.getString("donor_id");
                    Donor donor = donors.get(donorId);
                    if (donor == null) {
                        throw new IOException("Referensi donor tidak ditemukan di database: " + donorId);
                    }
                    FoodItem food = FoodItem.fromSnapshot(
                            rs.getString("type"),
                            rs.getString("id"),
                            rs.getString("name"),
                            donor,
                            Unit.valueOf(rs.getString("unit")),
                            new BigDecimal(rs.getString("quantity")),
                            Instant.parse(rs.getString("declared_expiry")),
                            StorageCondition.valueOf(rs.getString("storage")),
                            rs.getBoolean("storage_verified"),
                            FoodStatus.valueOf(rs.getString("status"))
                    );
                    center.addFoodItem(food);
                    foods.put(food.getId(), food);
                }
            }

            // 4. Load batches (sebagai PLANNED lebih dulu agar item bisa ditambahkan)
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT id, eta, status, received_at FROM batches ORDER BY id");
                 ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String id = rs.getString("id");
                    Instant eta = Instant.parse(rs.getString("eta"));
                    String status = rs.getString("status");
                    String receivedAt = rs.getString("received_at");

                    DistributionBatch batch = new DistributionBatch(id, eta);
                    batches.put(id, batch);
                    batchRecords.add(new BatchRecord(id, status, receivedAt));
                }
            }

            // 5. Load allocations
            try (PreparedStatement ps = conn.prepareStatement(
                    "SELECT batch_id, food_id, recipient_id, quantity, score FROM allocations")) {
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        String batchId = rs.getString("batch_id");
                        String foodId = rs.getString("food_id");
                        String recipientId = rs.getString("recipient_id");

                        DistributionBatch batch = batches.get(batchId);
                        FoodItem food = foods.get(foodId);
                        Recipient recipient = recipients.get(recipientId);
                        if (batch == null || food == null || recipient == null) {
                            throw new IOException("Referensi alokasi tidak valid di database: "
                                    + batchId + " / " + foodId + " / " + recipientId);
                        }
                        batch.addItem(food, recipient, new BigDecimal(rs.getString("quantity")),
                                rs.getDouble("score"));
                    }
                }
            }

            // 6. Pulihkan status batch (RECEIVED / CANCELLED)
            for (BatchRecord record : batchRecords) {
                DistributionBatch batch = batches.get(record.id());
                BatchStatus state = BatchStatus.valueOf(record.status());
                if (state == BatchStatus.RECEIVED) {
                    if (record.receivedAt() == null || record.receivedAt().isBlank()) {
                        throw new IOException("Batch RECEIVED wajib memiliki received_at: " + record.id());
                    }
                    batch.confirm(Instant.parse(record.receivedAt()));
                } else if (state == BatchStatus.CANCELLED) {
                    batch.cancel();
                }
                center.addDistributionBatch(batch);
            }

            return center;
        } catch (SQLException | InvalidAllocationException | IllegalArgumentException | DateTimeParseException ex) {
            throw new IOException("Gagal memuat data SQLite (" + databasePath + "): " + ex.getMessage(), ex);
        }
    }

    @Override
    public void save(DistributionCenter center) throws IOException {
        try (Connection conn = connect()) {
            ensureSchema(conn);
            conn.setAutoCommit(false);

            try {
                // Hapus dari tabel anak ke induk agar tidak melanggar Foreign Key
                try (Statement stmt = conn.createStatement()) {
                    stmt.executeUpdate("DELETE FROM allocations");
                    stmt.executeUpdate("DELETE FROM batches");
                    stmt.executeUpdate("DELETE FROM food_inventory");
                    stmt.executeUpdate("DELETE FROM recipients");
                    stmt.executeUpdate("DELETE FROM donors");
                }

                // 1. Simpan donors
                try (PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO donors (id, type, name, contact) VALUES (?, ?, ?, ?)")) {
                    List<Donor> sortedDonors = center.donors().values().stream()
                            .sorted(Comparator.comparing(Donor::getId)).toList();
                    for (Donor d : sortedDonors) {
                        ps.setString(1, d.getId());
                        ps.setString(2, d.type());
                        ps.setString(3, d.getName());
                        ps.setString(4, d.getContact());
                        ps.addBatch();
                    }
                    ps.executeBatch();
                }

                // 2. Simpan recipients
                try (PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO recipients (id, name, category, vulnerability, urgency, unit, remaining_demand, accepted_storage) VALUES (?, ?, ?, ?, ?, ?, ?, ?)")) {
                    List<Recipient> sortedRecipients = center.recipients().values().stream()
                            .sorted(Comparator.comparing(Recipient::getId)).toList();
                    for (Recipient r : sortedRecipients) {
                        String storageStr = r.getAcceptedStorage().stream()
                                .map(Enum::name).sorted().collect(Collectors.joining("|"));
                        ps.setString(1, r.getId());
                        ps.setString(2, r.getName());
                        ps.setString(3, r.getCategory().name());
                        ps.setInt(4, r.getVulnerability());
                        ps.setInt(5, r.getUrgency());
                        ps.setString(6, r.getUnit().name());
                        ps.setString(7, r.getRemainingDemand().toPlainString());
                        ps.setString(8, storageStr);
                        ps.addBatch();
                    }
                    ps.executeBatch();
                }

                // 3. Simpan food_inventory
                try (PreparedStatement ps = conn.prepareStatement(
                        "INSERT INTO food_inventory (id, type, name, donor_id, unit, quantity, declared_expiry, storage, storage_verified, status) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)")) {
                    List<FoodItem> sortedFoods = center.inventory().values().stream()
                            .sorted(Comparator.comparing(FoodItem::getId)).toList();
                    for (FoodItem f : sortedFoods) {
                        ps.setString(1, f.getId());
                        ps.setString(2, foodType(f));
                        ps.setString(3, f.getName());
                        ps.setString(4, f.getDonor().getId());
                        ps.setString(5, f.getUnit().name());
                        ps.setString(6, f.getQuantity().toPlainString());
                        ps.setString(7, f.getDeclaredExpiry().toString());
                        ps.setString(8, f.getStorage().name());
                        ps.setInt(9, f.isStorageVerified() ? 1 : 0);
                        ps.setString(10, f.getStatus().name());
                        ps.addBatch();
                    }
                    ps.executeBatch();
                }

                // 4. Simpan batches & allocations
                List<DistributionBatch> sortedBatches = center.batches().values().stream()
                        .sorted(Comparator.comparing(DistributionBatch::getId)).toList();

                try (PreparedStatement psBatch = conn.prepareStatement(
                        "INSERT INTO batches (id, eta, status, received_at) VALUES (?, ?, ?, ?)")) {
                    for (DistributionBatch b : sortedBatches) {
                        psBatch.setString(1, b.getId());
                        psBatch.setString(2, b.getEta().toString());
                        psBatch.setString(3, b.getStatus().name());
                        psBatch.setString(4, b.getReceivedAt() == null ? null : b.getReceivedAt().toString());
                        psBatch.addBatch();
                    }
                    psBatch.executeBatch();
                }

                try (PreparedStatement psAlloc = conn.prepareStatement(
                        "INSERT INTO allocations (batch_id, food_id, recipient_id, quantity, score) VALUES (?, ?, ?, ?, ?)")) {
                    for (DistributionBatch b : sortedBatches) {
                        for (AllocationItem item : b.getItems()) {
                            psAlloc.setString(1, b.getId());
                            psAlloc.setString(2, item.getFood().getId());
                            psAlloc.setString(3, item.getRecipient().getId());
                            psAlloc.setString(4, item.getQuantity().toPlainString());
                            psAlloc.setDouble(5, item.getScore());
                            psAlloc.addBatch();
                        }
                    }
                    psAlloc.executeBatch();
                }

                conn.commit();
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            }
        } catch (SQLException ex) {
            throw new IOException("Gagal menyimpan data ke SQLite (" + databasePath + "): "
                    + ex.getMessage(), ex);
        }
    }

    private static String foodType(FoodItem food) throws IOException {
        if (food == null) {
            throw new IOException("Tipe lot tidak didukung: null");
        }
        if (food instanceof PreparedMeal) return "PREPARED_MEAL";
        if (food instanceof PackagedFood) return "PACKAGED_FOOD";
        if (food instanceof FreshProduce) return "FRESH_PRODUCE";
        throw new IOException("Tipe lot tidak didukung: " + food.getClass().getName());
    }

    private record BatchRecord(String id, String status, String receivedAt) {}
}