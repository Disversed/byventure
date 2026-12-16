package com.byventure.app.data.remote.dto.request;

import java.math.BigDecimal;
import java.util.List;

/**
 * Тело запроса PUT /api/v1/travels/{travelId}/budget.
 * categoryIds == null — оставить текущий набор категорий поездки.
 */
public final class UpdateBudgetRequest {

    private final BigDecimal totalAmount;
    private final String currency;
    private final List<Integer> categoryIds;

    public UpdateBudgetRequest(BigDecimal totalAmount, String currency, List<Integer> categoryIds) {
        this.totalAmount = totalAmount;
        this.currency = currency;
        this.categoryIds = categoryIds;
    }
}
