package com.byventure.app.data.remote.dto.request;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Тело запроса PUT /api/v1/travels/{travelId}/expenses/{expenseId}. */
public final class UpdateExpenseRequest {

    private final Integer categoryId;
    private final String title;
    private final BigDecimal amount;
    private final LocalDate expenseDate;

    public UpdateExpenseRequest(Integer categoryId, String title, BigDecimal amount, LocalDate expenseDate) {
        this.categoryId = categoryId;
        this.title = title;
        this.amount = amount;
        this.expenseDate = expenseDate;
    }
}
