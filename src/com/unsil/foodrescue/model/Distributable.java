package com.unsil.foodrescue.model;

import java.time.Instant;

public interface Distributable {

    boolean canDistributeAt(Instant eta);
}
