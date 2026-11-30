package com.unsil.foodrescue.service;

import com.unsil.foodrescue.model.FoodItem;
import com.unsil.foodrescue.model.Recipient;
import java.math.BigDecimal;
import java.math.MathContext;
import java.time.Instant;
import java.util.Collection;
import java.util.Comparator;
import java.util.PriorityQueue;

public class PriorityCalculator {
    private static final Comparator<Candidate> ORDER = Comparator
            .comparingDouble(Candidate::score).reversed()
            .thenComparing(candidate -> candidate.recipient().getId());

    public double score(FoodItem food, Recipient recipient, Instant now) {
        BigDecimal demand = recipient.getRemainingDemand();
        double coverage = demand.signum() == 0 ? 0
                : food.getQuantity().min(demand).divide(demand, MathContext.DECIMAL64).doubleValue();
        double vulnerability = (recipient.getVulnerability() + recipient.getUrgency() - 2) / 8.0;
        return 100 * (0.45 * food.urgencyAt(now) + 0.35 * vulnerability + 0.20 * coverage);
    }

    public PriorityQueue<Candidate> rank(FoodItem food, Collection<Recipient> recipients,
                                         Instant now, Instant eta) {
        PriorityQueue<Candidate> queue = new PriorityQueue<>(ORDER);
        if (eta == null || eta.isBefore(now) || !food.canDistributeAt(eta)
                || food.getQuantity().signum() <= 0) {
            return queue;
        }
        for (Recipient recipient : recipients) {
            if (recipient.getUnit() == food.getUnit()
                    && recipient.getRemainingDemand().signum() > 0
                    && recipient.getAcceptedStorage().contains(food.getStorage())) {
                queue.add(new Candidate(recipient, score(food, recipient, now)));
            }
        }
        return queue;
    }

    public record Candidate(Recipient recipient, double score) {}
}
