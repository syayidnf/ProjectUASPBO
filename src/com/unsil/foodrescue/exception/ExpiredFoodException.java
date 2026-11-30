package com.unsil.foodrescue.exception;

import java.time.*;
import java.util.*;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.io.IOException;
import com.unsil.foodrescue.model.*;
import com.unsil.foodrescue.service.*;
import com.unsil.foodrescue.ui.*;

public class ExpiredFoodException extends Exception {

    public ExpiredFoodException(String message) {
        // TODO [STEP 1.1]: Gunakan pesan kontekstual ketika batas serah terlampaui.
        super(message);
    }
}
