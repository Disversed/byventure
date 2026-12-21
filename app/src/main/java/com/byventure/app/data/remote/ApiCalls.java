package com.byventure.app.data.remote;

import com.byventure.app.data.remote.dto.response.ErrorResponse;

import java.util.Collections;
import java.util.Map;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

/** Общий разбор ответов Retrofit: успех, ошибка сервера и сетевые ошибки. */
public final class ApiCalls {

    private ApiCalls() {
    }

    public static <T> void enqueue(Call<T> call, final ApiCallback<T> callback) {
        call.enqueue(new Callback<T>() {
            @Override
            public void onResponse(Call<T> call, Response<T> response) {
                if (response.isSuccessful()) {
                    T body = response.body();
                    if (body == null) {
                        callback.onError(ApiError.local("Сервер вернул пустой ответ"));
                    } else {
                        callback.onSuccess(body);
                    }
                } else {
                    callback.onError(parseError(response));
                }
            }

            @Override
            public void onFailure(Call<T> call, Throwable t) {
                if (call.isCanceled()) {
                    return;
                }
                callback.onError(ApiError.network(t));
            }
        });
    }

    /**
     * Для эндпоинтов без тела ответа (например, DELETE избранного с 204 No Content).
     * Успешный пустой ответ считается успехом, ошибки разбираются так же, как в enqueue.
     */
    public static void enqueueVoid(Call<Void> call, final ApiCallback<Void> callback) {
        call.enqueue(new Callback<Void>() {
            @Override
            public void onResponse(Call<Void> call, Response<Void> response) {
                if (response.isSuccessful()) {
                    callback.onSuccess(null);
                } else {
                    callback.onError(parseError(response));
                }
            }

            @Override
            public void onFailure(Call<Void> call, Throwable t) {
                if (call.isCanceled()) {
                    return;
                }
                callback.onError(ApiError.network(t));
            }
        });
    }

    private static ApiError parseError(Response<?> response) {
        String code = null;
        String message = "Ошибка сервера (" + response.code() + ")";
        Map<String, String> fieldErrors = Collections.emptyMap();

        ResponseBody errorBody = response.errorBody();
        if (errorBody != null) {
            try {
                ErrorResponse parsed = ApiClient.gson()
                        .fromJson(errorBody.charStream(), ErrorResponse.class);
                if (parsed != null) {
                    if (parsed.getCode() != null) code = parsed.getCode();
                    if (parsed.getMessage() != null && !parsed.getMessage().isEmpty()) {
                        message = parsed.getMessage();
                    }
                    if (parsed.getFieldErrors() != null) {
                        fieldErrors = parsed.getFieldErrors();
                    }
                }
            } catch (RuntimeException ignored) {
                // Тело ошибки не JSON — остаётся сообщение по умолчанию.
            }
        }

        return new ApiError(response.code(), code, message, fieldErrors, false, null);
    }
}
