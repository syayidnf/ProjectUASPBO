package com.unsil.foodrescue.model;

public class HotelDonor extends Donor {
    public HotelDonor(String id, String name) {
        super(id, name);
    }

    public HotelDonor(String id, String name, String contact) {
        super(id, name, contact);
    }

    @Override
    public String type() {
        return "HOTEL";
    }
}


