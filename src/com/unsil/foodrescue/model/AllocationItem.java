package com.unsil.foodrescue.model;

import java.time.*;
import java.util.*;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.io.IOException;
import com.unsil.foodrescue.exception.*;
import com.unsil.foodrescue.service.*;
import com.unsil.foodrescue.ui.*;

public class AllocationItem {
    private FoodItem food;
    private Recipient recipient;
    private BigDecimal quantity;
    private double score;

    AllocationItem(FoodItem food, Recipient recipient, BigDecimal quantity, double score) {
        // TODO [STEP 4.1]: Isi data alokasi setelah divalidasi oleh batch.
    }

    public FoodItem getFood() {
        return food;
    }

    public Recipient getRecipient() {
        return recipient;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public double getScore() {
        return score;
    }
}
