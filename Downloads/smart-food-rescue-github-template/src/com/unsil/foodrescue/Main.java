package com.unsil.foodrescue;

import java.time.*;
import java.util.*;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.io.IOException;
import com.unsil.foodrescue.model.*;
import com.unsil.foodrescue.exception.*;
import com.unsil.foodrescue.service.*;
import com.unsil.foodrescue.ui.*;

public class Main {

    public static void main(String[] args) {
        // TODO [STEP 7.2]: Muat snapshot dan tangani IOException sebelum membuka menu.
        DistributionCenter center = new DistributionCenter();
        StorageService storage = new StorageService(Path.of("data"));
        FoodRescueService service = new FoodRescueService(center, new PriorityCalculator(), Clock.systemUTC());
        new ConsoleMenu(service, storage, center, new Scanner(System.in)).run();
    }
}
