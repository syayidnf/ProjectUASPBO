package com.unsil.foodrescue.model;

import java.time.*;
import java.util.*;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.io.IOException;
import com.unsil.foodrescue.exception.*;
import com.unsil.foodrescue.service.*;
import com.unsil.foodrescue.ui.*;

public abstract class Donor {
    private String id;
    private String name;
    private String contact;

    protected Donor(String id, String name) {
        // TODO [STEP 2.1]: Delegasikan dengan kontak kosong.
        this(id, name, "");
    }

    protected Donor(String id, String name, String contact) {
        // TODO [STEP 2.1]: Validasi ID dan delegasikan validasi nama ke setName.
    }

    public String getId() {
        // TODO [STEP 2.1]: Kembalikan identitas.
        return id;
    }

    public String getName() {
        // TODO [STEP 2.1]: Kembalikan nama.
        return name;
    }

    public String getContact() {
        // TODO [STEP 2.1]: Kembalikan kontak.
        return contact;
    }

    public void setName(String name) {
        // TODO [STEP 2.1]: Tolak nama kosong atau hanya spasi dengan IllegalArgumentException.
    }

    public abstract String type();
}
