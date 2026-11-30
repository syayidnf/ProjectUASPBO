package com.unsil.foodrescue.model;

import java.time.*;
import java.util.*;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.io.IOException;
import com.unsil.foodrescue.exception.*;
import com.unsil.foodrescue.service.*;
import com.unsil.foodrescue.ui.*;

public class RestaurantDonor extends Donor {
    public RestaurantDonor(String id, String name) {
        super(id, name);
    }

    public RestaurantDonor(String id, String name, String contact) {
        super(id, name, contact);
    }

    @Override
    public String type() {
        return "RESTAURANT";
    }
}


