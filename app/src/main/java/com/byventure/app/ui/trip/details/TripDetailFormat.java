package com.byventure.app.ui.trip.details;

import android.content.Context;

import androidx.annotation.Nullable;

import com.byventure.app.R;
import com.byventure.app.data.remote.ApiError;

import java.math.BigDecimal;
import java.util.Locale;

/** Форматирование и безопасная работа со строками/суммами на экране поездки. */
public final class TripDetailFormat {

    private TripDetailFormat() {
    }

    public static boolean hasText(@Nullable String value) {
        return value != null && !value.trim().isEmpty();
    }

    @Nullable
    public static String trimmedOrNull(@Nullable String value) {
        return hasText(value) ? value.trim() : null;
    }

    public static String textOr(@Nullable String value, String fallback) {
        return hasText(value) ? value.trim() : fallback;
    }

    public static String errorMessage(@Nullable Context context, @Nullable ApiError error) {
        if (error == null) {
            return context == null ? "" : context.getString(R.string.trip_detail_error);
        }
        if (error.isNetworkError()) {
            return context == null
                    ? "Нет соединения с сервером"
                    : context.getString(R.string.auth_error_network);
        }
        if (hasText(error.getMessage())) {
            return error.getMessage().trim();
        }
        return context == null
                ? "Не удалось загрузить данные"
                : context.getString(R.string.trip_detail_error);
    }

    /** Сумма с валютой из ответа сервера. Нули/пустые значения не превращаются в "null". */
    public static String formatAmount(@Nullable BigDecimal amount, @Nullable String currency) {
        BigDecimal value = amount == null ? BigDecimal.ZERO : amount;
        String number = value.stripTrailingZeros().toPlainString();
        String suffix = currencySuffix(currency);
        return suffix.isEmpty() ? number : number + " " + suffix;
    }

    private static String currencySuffix(@Nullable String currency) {
        if (!hasText(currency)) {
            return "";
        }
        String trimmed = currency.trim();
        String upper = trimmed.toUpperCase(Locale.ROOT);
        if ("BYN".equals(upper)) {
            return "Br";
        }
        return trimmed;
    }
}
