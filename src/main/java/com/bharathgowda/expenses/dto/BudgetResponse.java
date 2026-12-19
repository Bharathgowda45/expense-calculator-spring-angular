package com.bharathgowda.expenses.dto;

import java.math.BigDecimal;

public record BudgetResponse(String month, BigDecimal amount) {
}
