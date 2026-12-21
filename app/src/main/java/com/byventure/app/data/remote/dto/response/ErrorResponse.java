package com.byventure.app.data.remote.dto.response;

import java.util.Map;

/** Единый формат ошибок сервера (см. GlobalExceptionHandler). */
public final class ErrorResponse {

    private String code;
    private String message;
    private Map<String, String> fieldErrors;

    public String getCode() { return code; }
    public String getMessage() { return message; }
    public Map<String, String> getFieldErrors() { return fieldErrors; }
}
