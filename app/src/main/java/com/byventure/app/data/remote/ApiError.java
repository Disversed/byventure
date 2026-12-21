package com.byventure.app.data.remote;

import androidx.annotation.Nullable;

import java.util.Collections;
import java.util.Map;

/**
 * Ошибка запроса в удобном для UI виде.
 * Хранит HTTP-статус, машинный код сервера (UNAUTHORIZED, VALIDATION_ERROR и т.д.),
 * сообщение и ошибки по конкретным полям.
 */
public final class ApiError {

    private final int httpStatus;
    private final String code;
    private final String message;
    private final Map<String, String> fieldErrors;
    private final boolean networkError;
    @Nullable private final Throwable cause;

    public ApiError(int httpStatus,
                    @Nullable String code,
                    @Nullable String message,
                    @Nullable Map<String, String> fieldErrors,
                    boolean networkError,
                    @Nullable Throwable cause) {
        this.httpStatus = httpStatus;
        this.code = code == null ? "" : code;
        this.message = message == null ? "" : message;
        this.fieldErrors = fieldErrors == null ? Collections.emptyMap() : fieldErrors;
        this.networkError = networkError;
        this.cause = cause;
    }

    /** Сервер недоступен / нет интернета. */
    public static ApiError network(@Nullable Throwable cause) {
        return new ApiError(0, "NETWORK_ERROR", "", Collections.emptyMap(), true, cause);
    }

    /** Ошибка на стороне клиента (например, не удалось собрать запрос). */
    public static ApiError local(String message) {
        return new ApiError(0, "LOCAL_ERROR", message, Collections.emptyMap(), false, null);
    }

    public int getHttpStatus() { return httpStatus; }
    public String getCode() { return code; }
    public String getMessage() { return message; }
    public Map<String, String> getFieldErrors() { return fieldErrors; }
    public boolean isNetworkError() { return networkError; }
    @Nullable public Throwable getCause() { return cause; }

    public boolean isUnauthorized() {
        return httpStatus == 401;
    }

    public boolean isInvalidCredentials() {
        return "INVALID_CREDENTIALS".equals(code);
    }
}
