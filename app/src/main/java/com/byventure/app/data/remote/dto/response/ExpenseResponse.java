package com.byventure.app.data.remote.dto.response;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

/** Трата по поездке. */
public final class ExpenseResponse {

    private Long id;
    private Long travelId;
    private Integer categoryId;
    private String categoryCode;
    private String categoryName;
    private String title;
    private BigDecimal amount;
    private LocalDate expenseDate;
    private Instant createdAt;

    public Long getId() { return id; }
    public Long getTravelId() { return travelId; }
    public Integer getCategoryId() { return categoryId; }
    public String getCategoryCode() { return categoryCode; }
    public String getCategoryName() { return categoryName; }
    public String getTitle() { return title; }
    public BigDecimal getAmount() { return amount; }
    public LocalDate getExpenseDate() { return expenseDate; }
    public Instant getCreatedAt() { return createdAt; }
}
