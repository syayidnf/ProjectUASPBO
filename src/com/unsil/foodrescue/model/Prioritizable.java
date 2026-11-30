package com.unsil.foodrescue.model;

import java.time.Instant;

public interface Prioritizable {

    double urgencyAt(Instant now);
}
