package com.bharathgowda.expenses;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import com.bharathgowda.expenses.repository.ExpenseRepository;
import com.bharathgowda.expenses.repository.MonthlyBudgetRepository;
import com.fasterxml.jackson.databind.ObjectMapper;

@SpringBootTest
@AutoConfigureMockMvc
class ExpenseApiTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ExpenseRepository expenses;

    @Autowired
    private MonthlyBudgetRepository budgets;

    private final ObjectMapper json = new ObjectMapper();

    @BeforeEach
    void clean() {
        expenses.deleteAll();
        budgets.deleteAll();
    }

    private String expenseJson(String title, String amount, String category, String date) {
        return """
                {"title":"%s","amount":%s,"category":"%s","date":"%s",
                 "paymentMethod":"UPI","note":"test note"}
                """.formatted(title, amount, category, date);
    }

    private long createExpense(String title, String amount, String category, String date) throws Exception {
        MvcResult result = mvc.perform(post("/api/expenses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(expenseJson(title, amount, category, date)))
                .andExpect(status().isCreated())
                .andReturn();
        return json.readTree(result.getResponse().getContentAsString())
                .path("expense").path("id").asLong();
    }

    @Test
    void healthIsPublic() throws Exception {
        mvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ok").value(true));
    }

    @Test
    void crudFlow() throws Exception {
        long id = createExpense("Coffee", "249.50", "Food", "2026-12-05");

        mvc.perform(get("/api/expenses").param("month", "2026-12"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.expenses.length()").value(1))
                .andExpect(jsonPath("$.expenses[0].title").value("Coffee"))
                .andExpect(jsonPath("$.expenses[0].amount").value(249.50));

        mvc.perform(put("/api/expenses/" + id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(expenseJson("Coffee large", "299", "Food", "2026-12-06")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.expense.amount").value(299.00));

        mvc.perform(delete("/api/expenses/" + id))
                .andExpect(status().isNoContent());

        mvc.perform(delete("/api/expenses/" + id))
                .andExpect(status().isNotFound());
    }

    @Test
    void searchAndCategoryFilter() throws Exception {
        createExpense("Groceries run", "1200", "Groceries", "2026-12-02");
        createExpense("Metro card", "200", "Transport", "2026-12-03");
        createExpense("Old month", "500", "Food", "2026-11-15");

        mvc.perform(get("/api/expenses").param("month", "2026-12").param("q", "groceries"))
                .andExpect(jsonPath("$.expenses.length()").value(1));
        mvc.perform(get("/api/expenses").param("month", "2026-12").param("category", "Transport"))
                .andExpect(jsonPath("$.expenses.length()").value(1));
        mvc.perform(get("/api/expenses").param("month", "2026-12"))
                .andExpect(jsonPath("$.expenses.length()").value(2));
    }

    @Test
    void summaryAndBudget() throws Exception {
        createExpense("Lunch", "300", "Food", "2026-12-01");
        createExpense("Dinner", "700.25", "Food", "2026-12-01");
        createExpense("Cab", "450", "Transport", "2026-12-02");

        mvc.perform(put("/api/budget").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"month\":\"2026-12\",\"amount\":2000}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.amount").value(2000.00));

        mvc.perform(get("/api/summary").param("month", "2026-12"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1450.25))
                .andExpect(jsonPath("$.count").value(3))
                .andExpect(jsonPath("$.budget").value(2000.00))
                .andExpect(jsonPath("$.remaining").value(549.75))
                .andExpect(jsonPath("$.byCategory[0].category").value("Food"))
                .andExpect(jsonPath("$.byDay.length()").value(2));

        mvc.perform(delete("/api/budget").param("month", "2026-12"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.amount").doesNotExist());

        mvc.perform(get("/api/budget").param("month", "2026-12"))
                .andExpect(jsonPath("$.amount").doesNotExist());
    }

    @Test
    void csvExport() throws Exception {
        createExpense("Coffee, large", "249.50", "Food", "2026-12-05");
        mvc.perform(get("/api/export.csv").param("month", "2026-12"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith("text/csv"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString(
                        "Date,Title,Category,Payment Method,Amount (INR),Note")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString(
                        "\"Coffee, large\"")));
    }

    @Test
    void validationErrorsAre400() throws Exception {
        mvc.perform(post("/api/expenses").contentType(MediaType.APPLICATION_JSON)
                        .content(expenseJson("", "100", "Food", "2026-12-05")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());

        mvc.perform(post("/api/expenses").contentType(MediaType.APPLICATION_JSON)
                        .content(expenseJson("X", "-5", "Food", "2026-12-05")))
                .andExpect(status().isBadRequest());

        mvc.perform(post("/api/expenses").contentType(MediaType.APPLICATION_JSON)
                        .content(expenseJson("X", "100", "Nope", "2026-12-05")))
                .andExpect(status().isBadRequest());

        mvc.perform(get("/api/expenses").param("month", "Dec-2026"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void metaListsCategoriesAndPaymentMethods() throws Exception {
        mvc.perform(get("/api/meta"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.categories[0]").value("Food"))
                .andExpect(jsonPath("$.paymentMethods[0]").value("UPI"));
    }
}
