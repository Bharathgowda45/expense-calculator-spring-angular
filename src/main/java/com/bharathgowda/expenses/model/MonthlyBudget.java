package com.bharathgowda.expenses.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "monthly_budgets")
public class MonthlyBudget {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Month key in YYYY-MM format. */
    @Column(name = "month_key", nullable = false, unique = true, length = 7)
    private String month;

    @Column(name = "amount_paise", nullable = false)
    private long amountPaise;

    protected MonthlyBudget() {
    }

    public MonthlyBudget(String month, long amountPaise) {
        this.month = month;
        this.amountPaise = amountPaise;
    }

    public void setAmountPaise(long amountPaise) {
        this.amountPaise = amountPaise;
    }

    public Long getId() { return id; }
    public String getMonth() { return month; }
    public long getAmountPaise() { return amountPaise; }
}
