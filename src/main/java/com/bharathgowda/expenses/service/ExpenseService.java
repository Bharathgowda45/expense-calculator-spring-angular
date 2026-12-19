package com.bharathgowda.expenses.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.bharathgowda.expenses.dto.BudgetResponse;
import com.bharathgowda.expenses.dto.ExpenseRequest;
import com.bharathgowda.expenses.dto.ExpenseResponse;
import com.bharathgowda.expenses.dto.SummaryResponse;
import com.bharathgowda.expenses.model.Expense;
import com.bharathgowda.expenses.model.MonthlyBudget;
import com.bharathgowda.expenses.repository.ExpenseRepository;
import com.bharathgowda.expenses.repository.MonthlyBudgetRepository;

@Service
public class ExpenseService {

    public static final List<String> CATEGORIES = List.of(
            "Food", "Groceries", "Transport", "Fuel", "Shopping",
            "Bills & Utilities", "Rent", "Health", "Entertainment",
            "Travel", "Education", "Other");

    public static final List<String> PAYMENT_METHODS = List.of(
            "UPI", "Card", "Cash", "Net Banking", "Other");

    private final ExpenseRepository expenses;
    private final MonthlyBudgetRepository budgets;

    public ExpenseService(ExpenseRepository expenses, MonthlyBudgetRepository budgets) {
        this.expenses = expenses;
        this.budgets = budgets;
    }

    public static YearMonth parseMonth(String month) {
        if (month == null || month.isBlank()) {
            return YearMonth.now();
        }
        try {
            return YearMonth.parse(month.trim());
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("month must be in YYYY-MM format");
        }
    }

    @Transactional(readOnly = true)
    public List<ExpenseResponse> list(String month, String category, String q) {
        YearMonth ym = parseMonth(month);
        String cat = (category == null || category.isBlank()) ? null : category.trim();
        String query = (q == null || q.isBlank()) ? null : q.trim();
        return expenses.search(ym.atDay(1), ym.plusMonths(1).atDay(1), cat, query)
                .stream().map(ExpenseResponse::from).toList();
    }

    @Transactional
    public ExpenseResponse create(ExpenseRequest request) {
        validate(request);
        Expense saved = expenses.save(new Expense(
                request.title().trim(), Money.toPaise(request.amount()),
                request.category(), request.date(), request.paymentMethod(),
                blankToNull(request.note())));
        return ExpenseResponse.from(saved);
    }

    @Transactional
    public ExpenseResponse update(Long id, ExpenseRequest request) {
        validate(request);
        Expense expense = expenses.findById(id)
                .orElseThrow(() -> new NotFoundException("Expense not found"));
        expense.update(request.title().trim(), Money.toPaise(request.amount()),
                request.category(), request.date(), request.paymentMethod(),
                blankToNull(request.note()));
        return ExpenseResponse.from(expenses.save(expense));
    }

    @Transactional
    public void delete(Long id) {
        if (!expenses.existsById(id)) {
            throw new NotFoundException("Expense not found");
        }
        expenses.deleteById(id);
    }

    @Transactional(readOnly = true)
    public SummaryResponse summary(String month) {
        YearMonth ym = parseMonth(month);
        List<Expense> rows = expenses
                .findByExpenseDateGreaterThanEqualAndExpenseDateLessThanOrderByExpenseDateDescIdDesc(
                        ym.atDay(1), ym.plusMonths(1).atDay(1));

        long totalPaise = rows.stream().mapToLong(Expense::getAmountPaise).sum();

        Map<String, List<Expense>> grouped = rows.stream()
                .collect(Collectors.groupingBy(Expense::getCategory));
        List<SummaryResponse.CategoryTotal> byCategory = grouped.entrySet().stream()
                .map(e -> new SummaryResponse.CategoryTotal(
                        e.getKey(),
                        Money.toRupees(e.getValue().stream().mapToLong(Expense::getAmountPaise).sum()),
                        e.getValue().size()))
                .sorted((a, b) -> b.total().compareTo(a.total()))
                .toList();

        Map<LocalDate, Long> daily = new TreeMap<>();
        rows.forEach(e -> daily.merge(e.getExpenseDate(), e.getAmountPaise(), Long::sum));
        List<SummaryResponse.DayTotal> byDay = daily.entrySet().stream()
                .map(e -> new SummaryResponse.DayTotal(e.getKey(), Money.toRupees(e.getValue())))
                .toList();

        Long budgetPaise = budgets.findByMonth(ym.toString())
                .map(MonthlyBudget::getAmountPaise).orElse(null);

        return new SummaryResponse(
                ym.toString(),
                Money.toRupees(totalPaise),
                rows.size(),
                budgetPaise == null ? null : Money.toRupees(budgetPaise),
                budgetPaise == null ? null : Money.toRupees(budgetPaise - totalPaise),
                byCategory,
                byDay);
    }

    @Transactional(readOnly = true)
    public BudgetResponse getBudget(String month) {
        YearMonth ym = parseMonth(month);
        BigDecimal amount = budgets.findByMonth(ym.toString())
                .map(b -> Money.toRupees(b.getAmountPaise())).orElse(null);
        return new BudgetResponse(ym.toString(), amount);
    }

    @Transactional
    public BudgetResponse setBudget(String month, BigDecimal amount) {
        YearMonth ym = parseMonth(month);
        if (amount == null) {
            budgets.deleteByMonth(ym.toString());
            return new BudgetResponse(ym.toString(), null);
        }
        if (amount.signum() < 0) {
            throw new IllegalArgumentException("Budget must not be negative");
        }
        long paise = Money.toPaise(amount);
        MonthlyBudget budget = budgets.findByMonth(ym.toString())
                .orElseGet(() -> new MonthlyBudget(ym.toString(), paise));
        budget.setAmountPaise(paise);
        budgets.save(budget);
        return new BudgetResponse(ym.toString(), Money.toRupees(paise));
    }

    @Transactional(readOnly = true)
    public String exportCsv(String month) {
        YearMonth ym = parseMonth(month);
        List<Expense> rows = expenses
                .findByExpenseDateGreaterThanEqualAndExpenseDateLessThanOrderByExpenseDateDescIdDesc(
                        ym.atDay(1), ym.plusMonths(1).atDay(1));
        StringBuilder csv = new StringBuilder("Date,Title,Category,Payment Method,Amount (INR),Note\n");
        for (Expense e : rows) {
            csv.append(e.getExpenseDate()).append(',')
               .append(csvField(e.getTitle())).append(',')
               .append(csvField(e.getCategory())).append(',')
               .append(csvField(e.getPaymentMethod())).append(',')
               .append(Money.toRupees(e.getAmountPaise()).toPlainString()).append(',')
               .append(csvField(e.getNote() == null ? "" : e.getNote()))
               .append('\n');
        }
        return csv.toString();
    }

    private void validate(ExpenseRequest request) {
        if (!CATEGORIES.contains(request.category())) {
            throw new IllegalArgumentException("Unknown category: " + request.category());
        }
        if (!PAYMENT_METHODS.contains(request.paymentMethod())) {
            throw new IllegalArgumentException("Unknown payment method: " + request.paymentMethod());
        }
    }

    private static String blankToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }

    private static String csvField(String value) {
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    public static class NotFoundException extends RuntimeException {
        public NotFoundException(String message) {
            super(message);
        }
    }
}
