package com.bharathgowda.expenses.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.bharathgowda.expenses.model.Expense;
import com.bharathgowda.expenses.service.Money;

public record ExpenseResponse(
        Long id,
        String title,
        BigDecimal amount,
        String category,
        LocalDate date,
        String paymentMethod,
        String note) {

    public static ExpenseResponse from(Expense e) {
        return new ExpenseResponse(e.getId(), e.getTitle(), Money.toRupees(e.getAmountPaise()),
                e.getCategory(), e.getExpenseDate(), e.getPaymentMethod(), e.getNote());
    }
}
