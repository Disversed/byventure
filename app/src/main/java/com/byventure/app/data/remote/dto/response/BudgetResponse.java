package com.byventure.app.data.remote.dto.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

/** Ответ GET/PUT /api/v1/travels/{travelId}/budget. */
public final class BudgetResponse {

    private Long id;
    private BigDecimal totalAmount;
    private String currency;
    private BigDecimal spentAmount;
    private BigDecimal remainingAmount;
    private Instant updatedAt;
    private List<BudgetCategoryBreakdownResponse> categories;

    public Long getId() { return id; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public String getCurrency() { return currency; }
    public BigDecimal getSpentAmount() { return spentAmount; }
    public BigDecimal getRemainingAmount() { return remainingAmount; }
    public Instant getUpdatedAt() { return updatedAt; }
    public List<BudgetCategoryBreakdownResponse> getCategories() { return categories; }
}
