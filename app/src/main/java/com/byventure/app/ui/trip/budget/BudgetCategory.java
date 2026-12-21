package com.byventure.app.ui.trip.budget;

import androidx.annotation.ColorRes;
import androidx.annotation.DrawableRes;
import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.byventure.app.R;

public enum BudgetCategory {

    ENTERTAINMENT(R.string.category_entertainment, R.color.category_entertainment, R.drawable.ic_plus),
    FOOD(R.string.category_food, R.color.category_food, R.drawable.ic_plus),
    TICKETS(R.string.category_tickets, R.color.category_tickets, R.drawable.ic_plus),
    HOUSING(R.string.category_housing, R.color.category_housing, R.drawable.ic_plus);

    @StringRes public final int labelRes;
    @ColorRes public final int colorRes;
    @DrawableRes public final int iconRes;

    BudgetCategory(@StringRes int labelRes, @ColorRes int colorRes, @DrawableRes int iconRes) {
        this.labelRes = labelRes;
        this.colorRes = colorRes;
        this.iconRes = iconRes;
    }

    /**
     * Код категории на сервере совпадает с именем enum (HOUSING, FOOD, TICKETS, ENTERTAINMENT).
     * Поэтому маппинг идёт по code, а не по порядковому номеру.
     */
    @Nullable
    public static BudgetCategory fromCode(@Nullable String code) {
        if (code == null) return null;
        for (BudgetCategory category : values()) {
            if (category.name().equalsIgnoreCase(code)) return category;
        }
        return null;
    }

    /** Цветная иконка категории для крупных карточек (бюджет, выбор категории траты). */
    @DrawableRes
    public int coloredIconRes() {
        switch (this) {
            case HOUSING:
                return R.drawable.ic_category_housing;
            case FOOD:
                return R.drawable.ic_category_food;
            case TICKETS:
                return R.drawable.ic_category_tickets;
            case ENTERTAINMENT:
            default:
                return R.drawable.ic_category_entertainment;
        }
    }
}
