package com.unsil.foodrescue.service;

import com.unsil.foodrescue.model.DistributionCenter;
import java.io.IOException;

public interface DataStore {
    DistributionCenter load() throws IOException;
    void save(DistributionCenter center) throws IOException;
}