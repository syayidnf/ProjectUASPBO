package com.unsil.foodrescue;

import com.unsil.foodrescue.service.FoodRescueService;
import com.unsil.foodrescue.service.PriorityCalculator;
import com.unsil.foodrescue.service.StorageService;
import com.unsil.foodrescue.ui.DesktopWindow;
import java.io.IOException;
import java.nio.file.Path;
import java.time.Clock;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;

public final class DesktopMain {
    private DesktopMain() {}

    public static void main(String[] args) {
        Path dataPath = args.length == 0 ? Path.of("data") : Path.of(args[0]);
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (ReflectiveOperationException | javax.swing.UnsupportedLookAndFeelException ignored) {
                // Gunakan tampilan bawaan Swing jika tema sistem tidak tersedia.
            }
            var storage = new StorageService(dataPath);
            try {
                var center = storage.load();
                var service = new FoodRescueService(center, new PriorityCalculator(), Clock.systemUTC());
                new DesktopWindow(service, storage, center).setVisible(true);
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(null, "Data gagal dimuat dari " + dataPath
                        + "\n" + ex.getMessage(), "FoodRescue", JOptionPane.ERROR_MESSAGE);
            }
        });
    }
}
