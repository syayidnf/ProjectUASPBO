package com.unsil.foodrescue.service;

import java.time.*;
import java.util.*;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.io.IOException;
import com.unsil.foodrescue.model.*;
import com.unsil.foodrescue.exception.*;
import com.unsil.foodrescue.ui.*;

public class StorageService {
    private Path root;

    public StorageService(Path root) {
        // TODO [STEP 6.2]: Tetapkan direktori data.
    }

    public DistributionCenter load() throws IOException {
        // TODO [STEP 6.2]: Muat snapshot utuh dalam urutan donor, penerima, lot, batch, rincian. Validasi referensi sebelum mengganti state.
        return null;
    }

    public void save(DistributionCenter center) throws IOException {
        // TODO [STEP 6.2]: Tulis snapshot UTF-8 ke generasi baru, lalu ganti penunjuk CURRENT dengan atomic move.
    }
}
