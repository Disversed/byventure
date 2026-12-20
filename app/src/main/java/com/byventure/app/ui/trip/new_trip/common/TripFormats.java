package com.byventure.app.ui.trip.new_trip.common;

import androidx.annotation.Nullable;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

public final class TripFormats {
    private static final Locale RU = new Locale("ru");
    public static final DateTimeFormatter DAY_HEADER = DateTimeFormatter.ofPattern("d MMMM", RU);
    public static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.yyyy", RU);
    public static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm", RU);

    private TripFormats() {}

    /** Сумма без лишних нулей после запятой: 1500.00 превращается в "1500", 25.50 в "25.5". */
    public static String money(@Nullable BigDecimal value) {
        if (value == null) return "0";
        BigDecimal trimmed = value.stripTrailingZeros();
        if (trimmed.scale() < 0) trimmed = trimmed.setScale(0);
        return trimmed.toPlainString();
    }

    /** MaterialDatePicker работает с UTC-полуночью. */
    public static long toPickerMillis(LocalDate d) {
        return d.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli();
    }

    public static LocalDate fromPickerMillis(long ms) {
        return Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate();
    }
}