package com.unsil.foodrescue.model;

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


