package com.bharathgowda.expenses.controller;

import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.bharathgowda.expenses.dto.BudgetRequest;
import com.bharathgowda.expenses.dto.BudgetResponse;
import com.bharathgowda.expenses.service.ExpenseService;

@RestController
@RequestMapping("/api/budget")
public class BudgetController {

    private final ExpenseService service;

    public BudgetController(ExpenseService service) {
        this.service = service;
    }

    @GetMapping
    public BudgetResponse get(@RequestParam(required = false) String month) {
        return service.getBudget(month);
    }

    @PutMapping
    public BudgetResponse put(@RequestBody BudgetRequest request) {
        return service.setBudget(request.month(), request.amount());
    }

    @DeleteMapping
    public BudgetResponse delete(@RequestParam(required = false) String month) {
        return service.setBudget(month, null);
    }
}
