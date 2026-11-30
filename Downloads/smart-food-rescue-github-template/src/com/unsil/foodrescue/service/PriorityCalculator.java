package com.unsil.foodrescue.service;

import java.time.*;
import java.util.*;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.io.IOException;
import com.unsil.foodrescue.model.*;
import com.unsil.foodrescue.exception.*;
import com.unsil.foodrescue.ui.*;

public class PriorityCalculator {

    public double score(FoodItem food, Recipient recipient, Instant now) {
        // TODO [STEP 5.1]: S = 100 x (0.45 U + 0.35 V + 0.20 C), dengan V = (kerentanan + urgensi - 2) / 8.
        return 0.0;
    }

    public PriorityQueue<Candidate> rank(FoodItem food, Collection<Recipient> recipients, Instant now, Instant eta) {
        // TODO [STEP 5.1]: Saring ETA, satuan, stok, kebutuhan, dan penyimpanan. Skor turun dan ID naik.
        return new PriorityQueue<>();
    }

    public record Candidate(Recipient recipient, double score) {
    }
}
