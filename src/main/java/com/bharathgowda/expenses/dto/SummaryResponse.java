package com.bharathgowda.expenses.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record SummaryResponse(
        String month,
        BigDecimal total,
        int count,
        BigDecimal budget,
        BigDecimal remaining,
        List<CategoryTotal> byCategory,
        List<DayTotal> byDay) {

    public record CategoryTotal(String category, BigDecimal total, int count) {
    }

    public record DayTotal(LocalDate date, BigDecimal total) {
    }
}
