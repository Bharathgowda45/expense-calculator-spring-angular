package com.bharathgowda.expenses.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.bharathgowda.expenses.dto.ExpenseRequest;
import com.bharathgowda.expenses.dto.ExpenseResponse;
import com.bharathgowda.expenses.dto.MetaResponse;
import com.bharathgowda.expenses.dto.SummaryResponse;
import com.bharathgowda.expenses.service.ExpenseService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api")
public class ExpenseController {

    private final ExpenseService service;

    public ExpenseController(ExpenseService service) {
        this.service = service;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of("ok", true, "service", "expense-calculator");
    }

    @GetMapping("/meta")
    public MetaResponse meta() {
        return new MetaResponse(ExpenseService.CATEGORIES, ExpenseService.PAYMENT_METHODS);
    }

    @GetMapping("/expenses")
    public Map<String, Object> list(
            @RequestParam(required = false) String month,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String q) {
        List<ExpenseResponse> expenses = service.list(month, category, q);
        return Map.of("month", ExpenseService.parseMonth(month).toString(), "expenses", expenses);
    }

    @PostMapping("/expenses")
    public ResponseEntity<Map<String, ExpenseResponse>> create(@Valid @RequestBody ExpenseRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("expense", service.create(request)));
    }

    @PutMapping("/expenses/{id}")
    public Map<String, ExpenseResponse> update(@PathVariable Long id,
                                               @Valid @RequestBody ExpenseRequest request) {
        return Map.of("expense", service.update(id, request));
    }

    @DeleteMapping("/expenses/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/summary")
    public SummaryResponse summary(@RequestParam(required = false) String month) {
        return service.summary(month);
    }

    @GetMapping(value = "/export.csv", produces = "text/csv")
    public ResponseEntity<String> exportCsv(@RequestParam(required = false) String month) {
        String key = ExpenseService.parseMonth(month).toString();
        return ResponseEntity.ok()
                .header("Content-Disposition", "attachment; filename=\"expenses-" + key + ".csv\"")
                .body(service.exportCsv(month));
    }
}
