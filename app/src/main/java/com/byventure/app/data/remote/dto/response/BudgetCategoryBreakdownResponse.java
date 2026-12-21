package com.byventure.app.data.remote.dto.response;

import java.math.BigDecimal;

/** Категория бюджета с суммой трат из GET /api/v1/travels/{travelId}. */
public final class BudgetCategoryBreakdownResponse {

    private Integer id;
    private String code;
    private String name;
    private String iconKey;
    private BigDecimal spentAmount;

    public Integer getId() { return id; }
    public String getCode() { return code; }
    public String getName() { return name; }
    public String getIconKey() { return iconKey; }
    public BigDecimal getSpentAmount() { return spentAmount; }
}
