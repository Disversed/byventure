package com.byventure.app.ui.trip.budget;

import android.content.Context;

import androidx.annotation.ColorRes;
import androidx.annotation.DrawableRes;
import androidx.annotation.Nullable;

import com.byventure.app.R;
import com.byventure.app.ui.trip.details.TripDetailFormat;

import java.util.Locale;

/** Иконки, цвета и подписи категорий бюджета (архивный экран поездки). */
public final class BudgetVisuals {

    private BudgetVisuals() {
    }

    @DrawableRes
    public static int iconRes(@Nullable String code, @Nullable String iconKey) {
        String c = normalizedCode(code);
        String k = iconKey == null ? "" : iconKey.trim().toLowerCase(Locale.ROOT);

        if ("HOUSING".equals(c) || k.contains("hous") || k.contains("home")) {
            return R.drawable.ic_category_housing;
        }
        if ("FOOD".equals(c) || k.contains("food") || k.contains("eat")) {
            return R.drawable.ic_category_food;
        }
        if ("TICKETS".equals(c) || k.contains("ticket")) {
            return R.drawable.ic_category_tickets;
        }
        if ("ENTERTAINMENT".equals(c) || k.contains("entertain") || k.contains("fun")) {
            return R.drawable.ic_category_entertainment;
        }
        if ("TRANSPORT".equals(c) || k.contains("transport") || k.contains("bus") || k.contains("train")) {
            return R.drawable.ic_category_transport;
        }
        return R.drawable.ic_category_tickets;
    }

    @ColorRes
    public static int colorRes(@Nullable String code, @Nullable String iconKey) {
        String c = normalizedCode(code);
        String k = iconKey == null ? "" : iconKey.trim().toLowerCase(Locale.ROOT);

        if ("HOUSING".equals(c) || k.contains("hous") || k.contains("home")) {
            return R.color.category_housing;
        }
        if ("FOOD".equals(c) || k.contains("food") || k.contains("eat")) {
            return R.color.category_food;
        }
        if ("TICKETS".equals(c) || k.contains("ticket")) {
            return R.color.category_tickets;
        }
        if ("ENTERTAINMENT".equals(c) || k.contains("entertain") || k.contains("fun")) {
            return R.color.category_entertainment;
        }
        if ("TRANSPORT".equals(c) || k.contains("transport") || k.contains("bus") || k.contains("train")) {
            return R.color.category_transport;
        }
        return R.color.category_tickets;
    }

    public static String categoryName(Context context, @Nullable String name, @Nullable String code) {
        if (TripDetailFormat.hasText(name)) {
            return name.trim();
        }
        String c = normalizedCode(code);
        if ("HOUSING".equals(c)) return context.getString(R.string.category_housing);
        if ("FOOD".equals(c)) return context.getString(R.string.category_food);
        if ("TICKETS".equals(c)) return context.getString(R.string.category_tickets);
        if ("ENTERTAINMENT".equals(c)) return context.getString(R.string.category_entertainment);
        if ("TRANSPORT".equals(c)) return context.getString(R.string.category_transport);
        if (TripDetailFormat.hasText(code)) return code.trim();
        return context.getString(R.string.trip_detail_category_fallback);
    }

    private static String normalizedCode(@Nullable String code) {
        return code == null ? "" : code.trim().toUpperCase(Locale.ROOT);
    }
}
