package com.bharathgowda.expenses.dto;

import java.util.List;

public record MetaResponse(List<String> categories, List<String> paymentMethods) {
}
