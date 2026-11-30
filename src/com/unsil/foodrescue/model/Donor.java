package com.unsil.foodrescue.model;

import java.time.*;
import java.util.*;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.io.IOException;
import com.unsil.foodrescue.exception.*;
import com.unsil.foodrescue.service.*;
import com.unsil.foodrescue.ui.*;
import java.util.Locale;

public abstract class Donor {
    private final String id;
    private String name;
    private final String contact;

    protected Donor(String id, String name) {
        this(id, name, "");
    }

    protected Donor(String id, String name, String contact) {
        this.id = requireText(id, "ID donor");
        setName(name);
        this.contact = contact == null ? "" : contact.trim();
    }

    private static String requireText(String value, String field) {
        if (value == null || value.trim().isEmpty()) {
            throw new IllegalArgumentException(field + " tidak boleh kosong.");
        }
        return value.trim();
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getContact() {
        return contact;
    }

    public void setName(String name) {
        this.name = requireText(name, "Nama donor");
    }

    public abstract String type();

    public static Donor fromType(String type, String id, String name, String contact) {
        if (type == null || type.trim().isEmpty()) {
            throw new IllegalArgumentException("Tipe donor tidak boleh kosong.");
        }

        return switch (type.trim().toUpperCase(Locale.ROOT)) {
            case "HOTEL" -> new HotelDonor(id, name, contact);
            case "RESTAURANT" -> new RestaurantDonor(id, name, contact);
            case "SUPERMARKET" -> new SupermarketDonor(id, name, contact);
            default -> throw new IllegalArgumentException("Tipe donor tidak dikenal: " + type);
        };
    }
}