package com.bharathgowda.expenses.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.bharathgowda.expenses.model.MonthlyBudget;

public interface MonthlyBudgetRepository extends JpaRepository<MonthlyBudget, Long> {

    Optional<MonthlyBudget> findByMonth(String month);

    void deleteByMonth(String month);
}
