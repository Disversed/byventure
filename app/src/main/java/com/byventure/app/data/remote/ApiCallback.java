package com.byventure.app.data.remote;

/**
 * Простой колбэк поверх Retrofit: успех — данные, ошибка — разобранный ApiError.
 * Колбэки Retrofit по умолчанию приходят в главном потоке, поэтому из них
 * можно напрямую обновлять LiveData и UI.
 */
public interface ApiCallback<T> {

    void onSuccess(T data);

    void onError(ApiError error);
}
