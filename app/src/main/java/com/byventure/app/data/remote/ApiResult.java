package com.byventure.app.data.remote;

import androidx.annotation.Nullable;

/** Результат запроса для ViewModel: либо данные, либо ошибка. */
public final class ApiResult<T> {

    @Nullable private final T data;
    @Nullable private final ApiError error;

    private ApiResult(@Nullable T data, @Nullable ApiError error) {
        this.data = data;
        this.error = error;
    }

    public static <T> ApiResult<T> success(T data) {
        return new ApiResult<>(data, null);
    }

    public static <T> ApiResult<T> failure(ApiError error) {
        return new ApiResult<>(null, error);
    }

    public boolean isSuccess() {
        return error == null;
    }

    @Nullable public T getData() { return data; }
    @Nullable public ApiError getError() { return error; }
}
