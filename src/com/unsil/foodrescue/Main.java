package com.unsil.foodrescue;

import java.io.IOException;
import java.time.Clock;
import java.util.Scanner;
import com.unsil.foodrescue.model.DistributionCenter;
import com.unsil.foodrescue.service.*;
import com.unsil.foodrescue.ui.*;

public class Main {

    public static void main(String[] args) {
        DistributionCenter center = new DistributionCenter();
        DataStore storage = new DatabaseService();
        try {
            center = storage.load();
            System.out.println("Data berhasil dimuat dari database SQLite.");
        } catch (IOException ex) {
            System.err.println("Gagal memuat data dari SQLite: " + ex.getMessage());
            System.err.println("Aplikasi dilanjutkan dengan state kosong.");
        }
        FoodRescueService service = new FoodRescueService(center, new PriorityCalculator(), Clock.systemUTC());
        try (Scanner input = new Scanner(System.in)) {
            new ConsoleMenu(service, storage, center, input).run();
        }
    }
}
