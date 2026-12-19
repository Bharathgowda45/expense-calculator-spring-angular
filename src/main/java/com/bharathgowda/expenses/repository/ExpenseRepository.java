package com.bharathgowda.expenses.repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.bharathgowda.expenses.model.Expense;

public interface ExpenseRepository extends JpaRepository<Expense, Long> {

    List<Expense> findByExpenseDateGreaterThanEqualAndExpenseDateLessThanOrderByExpenseDateDescIdDesc(
            LocalDate from, LocalDate to);

    @Query("""
            SELECT e FROM Expense e
            WHERE e.expenseDate >= :from AND e.expenseDate < :to
              AND (:category IS NULL OR e.category = :category)
              AND (:q IS NULL OR LOWER(e.title) LIKE LOWER(CONCAT('%', :q, '%'))
                              OR LOWER(COALESCE(e.note, '')) LIKE LOWER(CONCAT('%', :q, '%')))
            ORDER BY e.expenseDate DESC, e.id DESC
            """)
    List<Expense> search(@Param("from") LocalDate from, @Param("to") LocalDate to,
                         @Param("category") String category, @Param("q") String q);
}
