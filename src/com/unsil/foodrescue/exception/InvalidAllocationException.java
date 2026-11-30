package com.unsil.foodrescue.exception;

import java.time.*;
import java.util.*;
import java.math.BigDecimal;
import java.nio.file.Path;
import java.io.IOException;
import com.unsil.foodrescue.model.*;
import com.unsil.foodrescue.service.*;
import com.unsil.foodrescue.ui.*;


public class InvalidAllocationException extends Exception {

    public InvalidAllocationException(String message) {
        super(message);
    }
}

