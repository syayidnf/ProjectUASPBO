package com.unsil.foodrescue.ui;

import java.time.*;
import java.util.*;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.io.IOException;
import com.unsil.foodrescue.model.*;
import com.unsil.foodrescue.exception.*;
import com.unsil.foodrescue.service.*;

public class ConsoleMenu {
    private FoodRescueService service;
    private StorageService storage;
    private DistributionCenter center;
    private Scanner input;

    public ConsoleMenu(FoodRescueService service, StorageService storage, DistributionCenter center, Scanner input) {
        // TODO [STEP 7.1]: Simpan dependensi CLI.
    }

    public void run() {
        // TODO [STEP 7.1]: Hubungkan pilihan menu dengan service dan tangani kesalahan input.
        System.out.println("SaveBite | Template Java D22 | Lanjutkan PANDUAN_PENGERJAAN.md");
    }
}
