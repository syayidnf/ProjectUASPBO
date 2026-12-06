package com.unsil.foodrescue;

import com.unsil.foodrescue.service.DataStore;
import com.unsil.foodrescue.service.DatabaseService;
import com.unsil.foodrescue.service.FoodRescueService;
import com.unsil.foodrescue.service.PriorityCalculator;
import com.unsil.foodrescue.ui.DesktopWindow;
import java.io.IOException;
import java.time.Clock;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

public final class DesktopMain {
    private DesktopMain() {}

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (ReflectiveOperationException | javax.swing.UnsupportedLookAndFeelException ignored) {
                // Gunakan tampilan bawaan Swing jika tema sistem tidak tersedia.
            }
            DataStore storage = new DatabaseService();
            try {
                var center = storage.load();
                var service = new FoodRescueService(center, new PriorityCalculator(), Clock.systemUTC());
                new DesktopWindow(service, storage, center).setVisible(true);
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(null,
                        """
                        Gagal membuka atau memuat database SQLite.
                        Pastikan driver SQLite JDBC tersedia di folder lib/
                        dan folder database dapat ditulis.

                        Detail: %s""".formatted(ex.getMessage()),
                        "FoodRescue - Database Gagal",
                        JOptionPane.ERROR_MESSAGE);
            }
        });
    }
}