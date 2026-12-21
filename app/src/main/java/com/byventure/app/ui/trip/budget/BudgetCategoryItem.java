package com.byventure.app.ui.trip.budget;

import androidx.annotation.Nullable;

import java.math.BigDecimal;
import java.util.Objects;

/** Строка категории бюджета для архивного экрана поездки. */
public final class BudgetCategoryItem {

    @Nullable public final String name;
    @Nullable public final String code;
    @Nullable public final String iconKey;
    public final BigDecimal spent;
    @Nullable public final String currency;

    public BudgetCategoryItem(@Nullable String name, @Nullable String code,
                              @Nullable String iconKey, BigDecimal spent,
                              @Nullable String currency) {
        this.name = name;
        this.code = code;
        this.iconKey = iconKey;
        this.spent = spent == null ? BigDecimal.ZERO : spent;
        this.currency = currency;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof BudgetCategoryItem)) return false;
        BudgetCategoryItem that = (BudgetCategoryItem) o;
        return Objects.equals(name, that.name)
                && Objects.equals(code, that.code)
                && Objects.equals(iconKey, that.iconKey)
                && spent.equals(that.spent)
                && Objects.equals(currency, that.currency);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name, code, iconKey, spent, currency);
    }
}
