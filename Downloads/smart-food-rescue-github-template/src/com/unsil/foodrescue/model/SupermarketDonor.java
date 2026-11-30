package com.unsil.foodrescue.model;

import java.time.*;
import java.util.*;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.io.IOException;
import com.unsil.foodrescue.exception.*;
import com.unsil.foodrescue.service.*;
import com.unsil.foodrescue.ui.*;

public class SupermarketDonor extends Donor {

    public SupermarketDonor(String id, String name) {
        // TODO [STEP 2.1]: Gunakan konstruktor induk.
        super(id, name);
    }

    public SupermarketDonor(String id, String name, String contact) {
        // TODO [STEP 2.1]: Gunakan konstruktor lengkap induk.
        super(id, name, contact);
    }

    public String type() {
        return "SUPERMARKET";
    }
}
