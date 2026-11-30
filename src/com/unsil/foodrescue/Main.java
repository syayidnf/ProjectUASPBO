package com.unsil.foodrescue;

import java.nio.file.Path;
import java.io.IOException;
import java.time.Clock;
import java.util.Scanner;
import com.unsil.foodrescue.model.DistributionCenter;
import com.unsil.foodrescue.service.*;
import com.unsil.foodrescue.ui.*;

public class Main {

    public static void main(String[] args) {
        Path dataPath = args.length == 0 ? Path.of("data") : Path.of(args[0]);
        DistributionCenter center = new DistributionCenter();
        StorageService storage = new StorageService(dataPath);
        try {
            center = storage.load();
            System.out.println("Data berhasil dimuat dari " + dataPath + ".");
        } catch (IOException ex) {
            System.err.println("Gagal memuat data dari " + dataPath + ": " + ex.getMessage());
            System.err.println("Aplikasi dilanjutkan dengan state kosong; data sumber tidak diubah.");
        }
        FoodRescueService service = new FoodRescueService(center, new PriorityCalculator(), Clock.systemUTC());
        try (Scanner input = new Scanner(System.in)) {
            new ConsoleMenu(service, storage, center, input).run();
        }
    }
}
