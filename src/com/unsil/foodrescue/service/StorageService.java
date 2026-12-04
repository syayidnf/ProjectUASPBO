package com.unsil.foodrescue.service;

import com.unsil.foodrescue.exception.InvalidAllocationException;
import com.unsil.foodrescue.model.*;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.time.Instant;
import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public class StorageService implements DataStore {
    private static final String DONORS = "id,type,name,contact";
    private static final String RECIPIENTS =
            "id,name,category,vulnerability,urgency,unit,remainingDemand,acceptedStorage";
    private static final String FOOD =
            "id,type,name,donorId,unit,quantity,declaredExpiry,storage,storageVerified,status";
    private static final String BATCHES = "id,eta,status,receivedAt";
    private static final String ALLOCATIONS = "batchId,foodId,recipientId,quantity,score";
    private static final Pattern GENERATION = Pattern.compile("snapshot-[A-Za-z0-9-]+");
    private static final Pattern FIELD =
            Pattern.compile("\\G(?:\"((?:[^\"]|\"\")*)\"|([^,\"\\r\\n]*))(,|\\r\\n|\\n|\\r|\\z)");

    private final Path root;

    public StorageService(Path root) {
        this.root = Objects.requireNonNull(root);
    }

    @Override
    public DistributionCenter load() throws IOException {
        Path source = snapshotPath();
        DistributionCenter center = new DistributionCenter();
        Map<String, DistributionBatch> batches = new LinkedHashMap<>();
        Map<String, Donor> donors = new HashMap<>();
        Map<String, Recipient> recipients = new HashMap<>();
        Map<String, FoodItem> foods = new HashMap<>();
        try {
            for (var row : read(source, "donors", DONORS)) {
                Donor donor = Donor.fromType(row.get(1), row.get(0), row.get(2), row.get(3));
                center.addDonor(donor);
                donors.put(donor.getId(), donor);
            }
            for (var row : read(source, "recipients", RECIPIENTS)) {
                Set<StorageCondition> conditions = EnumSet.noneOf(StorageCondition.class);
                if (!row.get(7).isEmpty()) {
                    for (String condition : row.get(7).split("\\|", -1)) {
                        conditions.add(StorageCondition.valueOf(condition));
                    }
                }
                Recipient recipient = new Recipient(row.get(0), row.get(1),
                        RecipientCategory.valueOf(row.get(2)), Integer.parseInt(row.get(3)),
                        Integer.parseInt(row.get(4)), Unit.valueOf(row.get(5)),
                        new BigDecimal(row.get(6)), conditions);
                center.addRecipient(recipient);
                recipients.put(recipient.getId(), recipient);
            }
            for (var row : read(source, "food_inventory", FOOD)) {
                FoodItem food = FoodItem.fromSnapshot(row.get(1), row.get(0), row.get(2),
                        requireReference(donors, row.get(3), "donor"), Unit.valueOf(row.get(4)),
                        new BigDecimal(row.get(5)), Instant.parse(row.get(6)),
                        StorageCondition.valueOf(row.get(7)), parseBoolean(row.get(8)),
                        FoodStatus.valueOf(row.get(9)));
                center.addFoodItem(food);
                foods.put(food.getId(), food);
            }
            var batchRows = read(source, "batches", BATCHES);
            for (var row : batchRows) {
                DistributionBatch batch = new DistributionBatch(row.get(0), Instant.parse(row.get(1)));
                if (!batch.getId().equals(row.get(0)) || batches.putIfAbsent(batch.getId(), batch) != null) {
                    throw new IOException("ID batch tidak valid atau duplikat: " + row.get(0));
                }
            }
            for (var row : read(source, "allocations", ALLOCATIONS)) {
                DistributionBatch batch = requireReference(batches, row.get(0), "batch");
                batch.addItem(requireReference(foods, row.get(1), "lot"),
                        requireReference(recipients, row.get(2), "penerima"),
                        new BigDecimal(row.get(3)), Double.parseDouble(row.get(4)));
            }
            for (var row : batchRows) {
                DistributionBatch batch = batches.get(row.get(0));
                BatchStatus state = BatchStatus.valueOf(row.get(2));
                if (state == BatchStatus.RECEIVED) {
                    batch.confirm(Instant.parse(row.get(3)));
                } else if (!row.get(3).isEmpty()) {
                    throw new IOException("Waktu penerimaan hanya valid untuk batch RECEIVED.");
                } else if (state == BatchStatus.CANCELLED) {
                    batch.cancel();
                }
                center.addDistributionBatch(batch);
            }
            return center;
        } catch (InvalidAllocationException | IllegalArgumentException | java.time.DateTimeException ex) {
            throw new IOException("Snapshot SaveBite tidak valid: " + source, ex);
        }
    }

    @Override
    public void save(DistributionCenter center) throws IOException {
        Files.createDirectories(root);
        Path dir = Files.createTempDirectory(root, "snapshot-");
        var donors = center.donors().values().stream().sorted(Comparator.comparing(Donor::getId));
        var recipients = center.recipients().values().stream().sorted(Comparator.comparing(Recipient::getId));
        var food = center.inventory().values().stream().sorted(Comparator.comparing(FoodItem::getId));
        var batches = center.batches().values().stream()
                .sorted(Comparator.comparing(DistributionBatch::getId)).toList();

        write(dir, "donors", DONORS, donors.map(x ->
                row(x.getId(), x.type(), x.getName(), x.getContact())).toList());
        write(dir, "recipients", RECIPIENTS, recipients.map(x ->
                row(x.getId(), x.getName(), x.getCategory(), x.getVulnerability(), x.getUrgency(),
                        x.getUnit(), x.getRemainingDemand().toPlainString(),
                        x.getAcceptedStorage().stream().map(Enum::name).sorted()
                                .collect(Collectors.joining("|")))).toList());
        List<String> stockRows = new ArrayList<>();
        for (FoodItem x : food.toList()) {
            stockRows.add(row(x.getId(), type(x), x.getName(), x.getDonor().getId(), x.getUnit(),
                    x.getQuantity().toPlainString(), x.getDeclaredExpiry(), x.getStorage(),
                    x.isStorageVerified(), x.getStatus()));
        }
        write(dir, "food_inventory", FOOD, stockRows);
        write(dir, "batches", BATCHES, batches.stream().map(x ->
                row(x.getId(), x.getEta(), x.getStatus(), x.getReceivedAt())).toList());
        write(dir, "allocations", ALLOCATIONS, batches.stream().flatMap(batch ->
                batch.getItems().stream().map(x -> row(batch.getId(), x.getFood().getId(),
                        x.getRecipient().getId(), x.getQuantity().toPlainString(), x.getScore()))).toList());

        Path pointer = Files.createTempFile(root, "current-", ".tmp");
        try {
            Files.writeString(pointer, dir.getFileName() + "\n", StandardCharsets.UTF_8);
            Files.move(pointer, root.resolve("CURRENT"),
                    StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(pointer);
        }
    }

    private Path snapshotPath() throws IOException {
        Path pointer = root.resolve("CURRENT");
        String name;
        try {
            name = Files.readString(pointer, StandardCharsets.UTF_8).strip();
        } catch (NoSuchFileException ex) {
            return root;
        }
        if (!GENERATION.matcher(name).matches()) {
            throw new IOException("Penunjuk CURRENT tidak valid.");
        }
        return root.resolve(name);
    }

    private static <T> T requireReference(Map<String, T> index, String id, String kind)
            throws IOException {
        T value = index.get(id);
        if (value == null) {
            throw new IOException("Referensi " + kind + " tidak ditemukan: " + id);
        }
        return value;
    }

    private static boolean parseBoolean(String value) {
        return switch (value) {
            case "true" -> true;
            case "false" -> false;
            default -> throw new IllegalArgumentException("Nilai verifikasi tidak valid: " + value);
        };
    }

    private static String type(FoodItem food) throws IOException {
        if (food == null) {
            throw new IOException("Tipe lot tidak didukung: null");
        }
        if (food instanceof PreparedMeal) return "PREPARED_MEAL";
        if (food instanceof PackagedFood) return "PACKAGED_FOOD";
        if (food instanceof FreshProduce) return "FRESH_PRODUCE";
        throw new IOException("Tipe lot tidak didukung: " + food.getClass().getName());
    }

    private static List<List<String>> read(Path dir, String file, String header) throws IOException {
        Path path = dir.resolve(file + ".csv");
        String csv = Files.readString(path, StandardCharsets.UTF_8);
        if (csv.startsWith("\uFEFF")) {
            csv = csv.substring(1);
        }
        var matcher = FIELD.matcher(csv);
        List<List<String>> records = new ArrayList<>();
        List<String> fields = new ArrayList<>();
        int offset = 0;
        while (offset < csv.length() || !fields.isEmpty()) {
            if (!matcher.find() || matcher.start() != offset) {
                throw new IOException("Format CSV salah di " + path + " pada karakter " + offset);
            }
            offset = matcher.end();
            fields.add(matcher.group(1) == null ? matcher.group(2)
                    : matcher.group(1).replace("\"\"", "\""));
            if (!matcher.group(3).equals(",")) {
                records.add(fields);
                fields = new ArrayList<>();
            }
        }
        List<String> expected = List.of(header.split(","));
        if (records.isEmpty() || !records.remove(0).equals(expected)) {
            throw new IOException("Header CSV tidak sesuai: " + path);
        }
        for (var record : records) {
            if (record.size() != expected.size()) {
                throw new IOException("Jumlah kolom CSV tidak sesuai: " + path);
            }
        }
        return records;
    }

    private static String row(Object... fields) {
        return Arrays.stream(fields).map(x -> x == null ? "" : x.toString())
                .map(x -> "\"" + x.replace("\"", "\"\"") + "\"")
                .collect(Collectors.joining(","));
    }

    private static void write(Path dir, String name, String header, List<String> rows) throws IOException {
        try (var writer = Files.newBufferedWriter(dir.resolve(name + ".csv"), StandardCharsets.UTF_8)) {
            writer.write(header);
            writer.newLine();
            for (String row : rows) {
                writer.write(row);
                writer.newLine();
            }
        }
    }
}
