package com.unsil.foodrescue.ui;

import com.unsil.foodrescue.exception.ExpiredFoodException;
import com.unsil.foodrescue.exception.InsufficientStockException;
import com.unsil.foodrescue.exception.InvalidAllocationException;
import com.unsil.foodrescue.model.*;
import com.unsil.foodrescue.service.FoodRescueService;
import com.unsil.foodrescue.service.DataStore;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.time.format.DateTimeParseException;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.Locale;
import java.util.Objects;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

public final class DesktopWindow extends JFrame {
    private static final Color GREEN = new Color(18, 91, 73);
    private final FoodRescueService service;
    private final DataStore storage;
    private final DistributionCenter center;
    private final JTable stock = table("ID unik lot", "Makanan", "Donor", "Jumlah", "Satuan", "Batas aman (UTC)", "Status");
    private final JTable donors = table("ID unik", "Nama", "Tipe", "Kontak");
    private final JTable recipients = table("ID unik", "Nama", "Kategori", "Kebutuhan", "Satuan");
    private final JTable batches = table("ID unik batch", "ETA (UTC)", "Status", "Diterima (UTC)");
    private final JTable details = table("Lot (ID - makanan)", "Penerima (ID - nama)",
            "Jumlah", "Satuan", "Skor");
    private final JLabel impact = new JLabel();
    private final JLabel status = new JLabel(" ");
    private final JComboBox<String> stockFilter = new JComboBox<>(new String[]{"Semua status", "Tersedia"});
    private boolean pendingSave;

    public DesktopWindow(FoodRescueService service, DataStore storage, DistributionCenter center) {
        super("FoodRescue");
        this.service = Objects.requireNonNull(service);
        this.storage = Objects.requireNonNull(storage);
        this.center = Objects.requireNonNull(center);

        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent event) { closeWindow(); }
        });
        var root = new JPanel(new BorderLayout(0, 12));
        root.setBorder(BorderFactory.createEmptyBorder(14, 16, 12, 16));
        setContentPane(root);

        var header = new JPanel(new BorderLayout(12, 0));
        var title = new JLabel("FoodRescue");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 28f));
        title.setForeground(GREEN);
        header.add(title, BorderLayout.WEST);
        var actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.add(button("Segarkan", () -> perform("Data disegarkan.", () -> {}, false)));
        actions.add(button("Simpan data", this::save));
        header.add(actions, BorderLayout.EAST);
        root.add(header, BorderLayout.NORTH);

        var tabs = new JTabbedPane();
        tabs.addTab("Stok", tab(stock, button("Catat donasi", this::donationForm), stockFilter));
        tabs.addTab("Donor", tab(donors, button("Tambah donor", this::donorForm)));
        tabs.addTab("Penerima", tab(recipients, button("Tambah penerima", this::recipientForm)));

        var split = new JSplitPane(JSplitPane.VERTICAL_SPLIT,
                new JScrollPane(batches), new JScrollPane(details));
        split.setResizeWeight(0.6);
        tabs.addTab("Distribusi", tab(split, button("Buat alokasi", this::allocationForm),
                button("Konfirmasi penerimaan", () -> changeBatch(true)),
                button("Batalkan batch", () -> changeBatch(false))));
        batches.getSelectionModel().addListSelectionListener(event -> showDetails());

        var report = new JPanel(new BorderLayout());
        report.setBorder(BorderFactory.createEmptyBorder(18, 16, 18, 16));
        impact.setFont(impact.getFont().deriveFont(18f));
        report.add(impact, BorderLayout.NORTH);
        tabs.addTab("Dampak", report);
        root.add(tabs, BorderLayout.CENTER);
        root.add(status, BorderLayout.SOUTH);

        stockFilter.addActionListener(event -> loadStock());
        refreshEligibility();
        refresh();
        status.setText("Data database SQLite berhasil dimuat.");
        setMinimumSize(new Dimension(780, 480));
        setSize(980, 620);
        setLocationRelativeTo(null);
    }

    private static JPanel tab(JTable table, JComponent... actions) {
        return tab(new JScrollPane(table), actions);
    }

    private static JPanel tab(JComponent body, JComponent... actions) {
        var pane = new JPanel(new BorderLayout(0, 8));
        pane.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        var bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        for (JComponent action : actions) bar.add(action);
        pane.add(bar, BorderLayout.NORTH);
        pane.add(body, BorderLayout.CENTER);
        return pane;
    }

    private static JButton button(String caption, Runnable action) {
        var button = new JButton(caption);
        button.addActionListener(event -> action.run());
        return button;
    }

    private static JTable table(String... columns) {
        var table = new JTable(new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        });
        table.setRowHeight(27);
        table.setAutoCreateRowSorter(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setFillsViewportHeight(true);
        return table;
    }

    private static DefaultTableModel rows(JTable table) {
        return (DefaultTableModel) table.getModel();
    }

    private void refresh() {
        String selected = selectedBatch();
        loadStock();
        rows(donors).setRowCount(0);
        center.donors().values().stream().sorted(Comparator.comparing(Donor::getId))
                .forEach(d -> rows(donors).addRow(new Object[]{d.getId(), d.getName(), d.type(), d.getContact()}));
        rows(recipients).setRowCount(0);
        center.recipients().values().stream().sorted(Comparator.comparing(Recipient::getId))
                .forEach(r -> rows(recipients).addRow(new Object[]{r.getId(), r.getName(),
                        r.getCategory(), r.getRemainingDemand().toPlainString(), r.getUnit()}));
        rows(batches).setRowCount(0);
        center.batches().values().stream().sorted(Comparator.comparing(DistributionBatch::getId))
                .forEach(b -> rows(batches).addRow(new Object[]{b.getId(), b.getEta(), b.getStatus(), b.getReceivedAt()}));
        if (selected != null) selectBatch(selected);
        showDetails();

        var totals = service.impactReport();
        impact.setText("<html><b>Makanan diterima</b><br><br> "
                + totals.getOrDefault(Unit.PORTION, BigDecimal.ZERO).toPlainString() + " porsi<br>"
                + totals.getOrDefault(Unit.KG, BigDecimal.ZERO).toPlainString() + " kg</html>");
    }

    private void loadStock() {
        rows(stock).setRowCount(0);
        var list = stockFilter.getSelectedIndex() == 1 ? service.findStock()
                : center.inventory().values().stream().sorted(Comparator.comparing(FoodItem::getId)).toList();
        list.forEach(f -> rows(stock).addRow(new Object[]{f.getId(), f.getName(), f.getDonor().getName(),
                f.getQuantity().toPlainString(), f.getUnit(), f.safeUntil(), f.getStatus()}));
    }

    private String selectedBatch() {
        int row = batches.getSelectedRow();
        return row < 0 ? null : (String) batches.getValueAt(row, 0);
    }

    private void selectBatch(String id) {
        for (int row = 0; row < batches.getRowCount(); row++) {
            if (id.equals(batches.getValueAt(row, 0))) {
                batches.setRowSelectionInterval(row, row);
                return;
            }
        }
    }

    private void showDetails() {
        rows(details).setRowCount(0);
        String selected = selectedBatch();
        if (selected == null) return;
        var batch = center.batches().get(selected);
        for (var item : batch.getItems()) {
            rows(details).addRow(new Object[]{named(item.getFood().getId(), item.getFood().getName()),
                    named(item.getRecipient().getId(), item.getRecipient().getName()),
                    item.getQuantity().toPlainString(), item.getFood().getUnit(),
                    String.format(Locale.ROOT, "%.2f", item.getScore())});
        }
    }

    private void donorForm() {
        var form = new Form();
        var id = form.text("ID unik donor", "");
        var name = form.text("Nama donor", "");
        var type = form.choice("Tipe", "RESTAURANT", "HOTEL", "SUPERMARKET");
        var contact = form.text("Kontak (opsional)", "");
        edit("Tambah donor", form, "Donor berhasil ditambahkan.", () ->
                service.registerDonor(Donor.fromType(chosen(type), value(id), value(name), value(contact))));
    }

    private void recipientForm() {
        var form = new Form();
        var id = form.text("ID unik penerima", "");
        var name = form.text("Nama penerima", "");
        var category = form.choice("Kategori", RecipientCategory.values());
        var vulnerability = form.level("Kerentanan (1–5)");
        var urgency = form.level("Urgensi (1–5)");
        var unit = form.choice("Satuan", Unit.values());
        var demand = form.text("Kebutuhan", "");
        var ambient = form.check("Terima penyimpanan biasa");
        var chilled = form.check("Terima penyimpanan dingin");
        edit("Tambah penerima", form, "Penerima berhasil ditambahkan.", () -> {
            var accepted = EnumSet.noneOf(StorageCondition.class);
            if (ambient.isSelected()) accepted.add(StorageCondition.AMBIENT);
            if (chilled.isSelected()) accepted.add(StorageCondition.CHILLED);
            if (accepted.isEmpty()) throw new IllegalArgumentException("Pilih kondisi penyimpanan yang diterima.");
            service.registerRecipient(new Recipient(value(id), value(name), chosen(category),
                    (int) vulnerability.getValue(), (int) urgency.getValue(),
                    chosen(unit), decimal(demand), accepted));
        });
    }

    private void donationForm() {
        if (center.donors().isEmpty()) {
            error("Daftarkan donor terlebih dahulu.");
            return;
        }
        var form = new Form();
        var id = form.text("ID unik lot", "");
        var name = form.text("Nama makanan", "");
        var donor = form.choice("Donor (ID - nama)", center.donors().values().stream()
                .sorted(Comparator.comparing(Donor::getId))
                .map(d -> new NamedChoice(d.getId(), d.getName()))
                .toArray(NamedChoice[]::new));
        var type = form.choice("Jenis", "PREPARED_MEAL", "PACKAGED_FOOD", "FRESH_PRODUCE");
        var unit = form.choice("Satuan", Unit.values());
        var qty = form.text("Kuantitas", "");
        var expiry = form.text("Kedaluwarsa (UTC)", suggestedTime(24 * 60));
        var condition = form.choice("Penyimpanan", StorageCondition.values());
        var verified = form.check("Penyimpanan terverifikasi");
        edit("Catat donasi", form, "Donasi berhasil dicatat.", () -> {
            Donor source = center.donors().get(chosen(donor).id());
            BigDecimal amount = decimal(qty);
            Instant time = instant(expiry);
            FoodItem item = switch (chosen(type)) {
                case "PREPARED_MEAL" -> new PreparedMeal(value(id), value(name), source,
                        chosen(unit), amount, time, chosen(condition), verified.isSelected());
                case "PACKAGED_FOOD" -> new PackagedFood(value(id), value(name), source,
                        chosen(unit), amount, time, chosen(condition), verified.isSelected());
                default -> new FreshProduce(value(id), value(name), source,
                        chosen(unit), amount, time, chosen(condition), verified.isSelected());
            };
            service.registerDonation(item);
        });
    }

    private void allocationForm() {
        var choices = service.findStock().stream()
                .sorted(Comparator.comparing(FoodItem::getId))
                .map(food -> new NamedChoice(food.getId(),
                        food.getName() + " - " + food.getDonor().getName()))
                .toArray(NamedChoice[]::new);
        if (choices.length == 0) {
            error("Stok tersedia kosong. Catat donasi yang masih layak terlebih dahulu.");
            return;
        }
        var form = new Form();
        var id = form.text("ID unik batch", "");
        var lot = form.choice("Lot (ID - makanan - donor)", choices);
        var eta = form.text("Perkiraan tiba (UTC)", suggestedTime(30));
        edit("Buat alokasi", form, "Alokasi berhasil dibuat.", () ->
                service.allocate(value(id), chosen(lot).id(), instant(eta)));
        selectBatch(value(id));
    }

    private void changeBatch(boolean confirm) {
        String id = selectedBatch();
        if (id == null) {
            error("Pilih batch pada tabel distribusi.");
            return;
        }
        String action = confirm ? "Konfirmasi penerimaan" : "Batalkan batch";
        if (JOptionPane.showConfirmDialog(this, action + " " + id + "?", "Distribusi",
                JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        perform(confirm ? "Penerimaan dikonfirmasi." : "Batch dibatalkan.", () -> {
            if (confirm) service.confirmReceipt(id);
            else service.cancelAllocation(id);
        }, true);
    }

    private void edit(String title, Form form, String message, Operation operation) {
        while (JOptionPane.showConfirmDialog(this, form.panel, title, JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            int previousLots = center.inventory().size();
            if (perform(message, operation, true)) return;
            if (center.inventory().size() != previousLots) return;
        }
    }

    private boolean perform(String message, Operation operation, boolean changes) {
        int previousLots = center.inventory().size();
        long previousTerminal = expiredOrCancelledCount();
        try {
            operation.run();
            if (changes) {
                pendingSave = true;
                save();
            }
            status.setText(message);
            return true;
        } catch (ExpiredFoodException | InvalidAllocationException | InsufficientStockException ex) {
            if (previousLots != center.inventory().size()
                    || previousTerminal != expiredOrCancelledCount()) {
                pendingSave = true;
                save();
            }
            error(ex.getMessage());
            return false;
        } catch (IllegalArgumentException ex) {
            error(ex.getMessage());
            return false;
        } finally {
            refreshEligibility();
            refresh();
        }
    }

    private void refreshEligibility() {
        long before = expiredOrCancelledCount();
        service.refreshEligibility();
        pendingSave |= before != expiredOrCancelledCount();
    }

    private long expiredOrCancelledCount() {
        return center.inventory().values().stream().filter(f -> f.getStatus() == FoodStatus.EXPIRED).count()
                + center.batches().values().stream().filter(b -> b.getStatus() == BatchStatus.CANCELLED).count();
    }

    private boolean save() {
        try {
            refreshEligibility();
            refresh();
            storage.save(center);
            pendingSave = false;
            status.setText("Data berhasil disimpan ke database SQLite.");
            return true;
        } catch (IOException ex) {
            error("Gagal menyimpan data. " + ex.getMessage());
            return false;
        }
    }

    private void closeWindow() {
        if (!pendingSave) {
            dispose();
            return;
        }
        int choice = JOptionPane.showOptionDialog(this, "Simpan perubahan sebelum keluar?",
                "FoodRescue", JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE,
                null, new String[]{"Simpan dan keluar", "Keluar tanpa simpan", "Kembali"}, "Simpan dan keluar");
        if (choice == 1 || (choice == 0 && save())) dispose();
    }

    private void error(String message) {
        JOptionPane.showMessageDialog(this, message, "FoodRescue", JOptionPane.WARNING_MESSAGE);
    }

    private static String value(JTextField field) { return field.getText().strip(); }

    private static <T> T chosen(JComboBox<T> box) { return box.getItemAt(box.getSelectedIndex()); }

    private static BigDecimal decimal(JTextField field) {
        try {
            return new BigDecimal(value(field).replace(',', '.'));
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("Masukkan kuantitas sebagai angka, misalnya 12 atau 2,5.");
        }
    }

    private static Instant instant(JTextField field) {
        try {
            return Instant.parse(value(field));
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException("Gunakan waktu UTC seperti 2026-12-05T07:00:00Z.");
        }
    }

    private static String suggestedTime(long minutes) {
        return Instant.now().plus(minutes, ChronoUnit.MINUTES).truncatedTo(ChronoUnit.MINUTES).toString();
    }

    private static String named(String id, String name) {
        return id + " - " + name;
    }

    private record NamedChoice(String id, String name) {
        @Override public String toString() { return named(id, name); }
    }

    @FunctionalInterface
    private interface Operation {
        void run() throws ExpiredFoodException, InsufficientStockException, InvalidAllocationException;
    }

    private static final class Form {
        private final JPanel panel = new JPanel(new GridLayout(0, 2, 12, 8));

        private <T extends JComponent> T add(String label, T control) {
            var caption = new JLabel(label);
            caption.setLabelFor(control);
            panel.add(caption);
            panel.add(control);
            return control;
        }

        JTextField text(String label, String initial) { return add(label, new JTextField(initial, 22)); }

        @SafeVarargs
        final <T> JComboBox<T> choice(String label, T... options) {
            return add(label, new JComboBox<>(options));
        }

        JSpinner level(String label) { return add(label, new JSpinner(new SpinnerNumberModel(3, 1, 5, 1))); }

        JCheckBox check(String label) { return add(label, new JCheckBox()); }
    }
}
