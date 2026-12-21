package com.byventure.app.ui.trip.details;

import androidx.annotation.Nullable;

import com.byventure.app.data.remote.ApiError;

/** Состояние загрузки одной секции экрана поездки. */
public final class SectionState<T> {

    public enum Status { LOADING, SUCCESS, ERROR }

    public final Status status;
    @Nullable public final T data;
    @Nullable public final ApiError error;

    private SectionState(Status status, @Nullable T data, @Nullable ApiError error) {
        this.status = status;
        this.data = data;
        this.error = error;
    }

    public static <T> SectionState<T> loading() {
        return new SectionState<>(Status.LOADING, null, null);
    }

    public static <T> SectionState<T> success(T data) {
        return new SectionState<>(Status.SUCCESS, data, null);
    }

    public static <T> SectionState<T> error(@Nullable ApiError error) {
        return new SectionState<>(Status.ERROR, null, error);
    }
}
