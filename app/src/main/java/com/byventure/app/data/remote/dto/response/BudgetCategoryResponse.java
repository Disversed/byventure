package com.byventure.app.data.remote.dto.response;

/** Элемент справочника /api/v1/budget-categories. */
public final class BudgetCategoryResponse {

    private Integer id;
    private String code;
    private String name;
    private String iconKey;

    public Integer getId() { return id; }
    public String getCode() { return code; }
    public String getName() { return name; }
    public String getIconKey() { return iconKey; }
}
