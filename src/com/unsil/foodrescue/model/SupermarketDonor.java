package com.unsil.foodrescue.model;

public class SupermarketDonor extends Donor {
    public SupermarketDonor(String id, String name) {
        super(id, name);
    }

    public SupermarketDonor(String id, String name, String contact) {
        super(id, name, contact);
    }

    @Override
    public String type() {
        return "SUPERMARKET";
    }
}


