package com.byventure.app.data.remote.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * Ответ /api/v1/travels/with-plan, /api/v1/travels/{id} и /api/v1/travels/current.
 * Содержит только те поля, которые нужны мобильному клиенту сейчас.
 * Остальные поля JSON Gson просто игнорирует.
 */
public final class TravelResponse {

    private Long id;
    private String title;
    private LocalDate startDate;
    private LocalDate endDate;
    private long durationDays;
    private BudgetSummary budget;

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getEndDate() { return endDate; }
    public long getDurationDays() { return durationDays; }
    public BudgetSummary getBudget() { return budget; }

    /** Полная информация о бюджете поездки вместе с разбивкой по категориям. */
    public static final class BudgetSummary {
        private Long id;
        private BigDecimal totalAmount;
        private String currency;
        private BigDecimal spentAmount;
        private BigDecimal remainingAmount;
        private List<BudgetCategoryBreakdownResponse> categories;

        public Long getId() { return id; }
        public BigDecimal getTotalAmount() { return totalAmount; }
        public String getCurrency() { return currency; }
        public BigDecimal getSpentAmount() { return spentAmount; }
        public BigDecimal getRemainingAmount() { return remainingAmount; }
        public List<BudgetCategoryBreakdownResponse> getCategories() { return categories; }
    }
}
