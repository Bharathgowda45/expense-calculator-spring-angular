package com.bharathgowda.expenses.dto;

import java.math.BigDecimal;

/** amount may be null to clear the budget for the month. */
public record BudgetRequest(String month, BigDecimal amount) {
}
