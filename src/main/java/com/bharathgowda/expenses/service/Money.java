package com.bharathgowda.expenses.service;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Converts between rupees (API/frontend) and paise (database). */
public final class Money {

    private Money() {
    }

    public static long toPaise(BigDecimal rupees) {
        return rupees.movePointRight(2).setScale(0, RoundingMode.HALF_UP).longValueExact();
    }

    public static BigDecimal toRupees(long paise) {
        return BigDecimal.valueOf(paise).movePointLeft(2).setScale(2, RoundingMode.UNNECESSARY);
    }
}
