package com.bharathgowda.expenses.model;

import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Amounts are stored as integer paise (1 rupee = 100 paise) to avoid
 * floating-point rounding. The API converts to/from rupees.
 */
@Entity
@Table(name = "expenses")
public class Expense {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String title;

    @Column(name = "amount_paise", nullable = false)
    private long amountPaise;

    @Column(nullable = false, length = 60)
    private String category;

    @Column(name = "expense_date", nullable = false)
    private LocalDate expenseDate;

    @Column(name = "payment_method", nullable = false, length = 40)
    private String paymentMethod;

    @Column(length = 500)
    private String note;

    protected Expense() {
    }

    public Expense(String title, long amountPaise, String category, LocalDate expenseDate,
                   String paymentMethod, String note) {
        this.title = title;
        this.amountPaise = amountPaise;
        this.category = category;
        this.expenseDate = expenseDate;
        this.paymentMethod = paymentMethod;
        this.note = note;
    }

    public void update(String title, long amountPaise, String category, LocalDate expenseDate,
                       String paymentMethod, String note) {
        this.title = title;
        this.amountPaise = amountPaise;
        this.category = category;
        this.expenseDate = expenseDate;
        this.paymentMethod = paymentMethod;
        this.note = note;
    }

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public long getAmountPaise() { return amountPaise; }
    public String getCategory() { return category; }
    public LocalDate getExpenseDate() { return expenseDate; }
    public String getPaymentMethod() { return paymentMethod; }
    public String getNote() { return note; }
}
