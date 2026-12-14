package com.byventure.app.data.remote;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.byventure.app.data.remote.dto.response.AuthResponse;
import com.byventure.app.data.remote.dto.response.UserResponse;

/**
 * Локальное хранилище сессии.
 *
 * Логика авторизации (совпадает с комментарием в AuthController на сервере):
 *  - если токен сохранён, при запуске приложение не показывает экран входа;
 *  - токен автоматически добавляется к защищённым запросам;
 *  - как только сервер вернул 401, токен и пользователь удаляются,
 *    а MainActivity показывает экран входа.
 */
public final class SessionManager {

    private static final String PREFS_NAME = "byventure_session";
    private static final String KEY_TOKEN = "token";
    private static final String KEY_USER_ID = "user_id";
    private static final String KEY_USERNAME = "username";
    private static final String KEY_CONTACT = "contact";
    private static final String KEY_AVATAR_URL = "avatar_url";

    private final SharedPreferences prefs;
    private final MutableLiveData<Boolean> unauthorizedEvent = new MutableLiveData<>(false);

    SessionManager(Context context) {
        prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    @Nullable
    public String getToken() {
        String token = prefs.getString(KEY_TOKEN, null);
        return token == null || token.isEmpty() ? null : token;
    }

    public boolean hasToken() {
        return getToken() != null;
    }

    public void saveSession(AuthResponse response) {
        if (response == null || response.getToken() == null) return;

        SharedPreferences.Editor editor = prefs.edit()
                .clear()
                .putString(KEY_TOKEN, response.getToken());

        UserResponse user = response.getUser();
        if (user != null) {
            if (user.getId() != null) editor.putLong(KEY_USER_ID, user.getId());
            if (user.getUsername() != null) editor.putString(KEY_USERNAME, user.getUsername());
            if (user.getContact() != null) editor.putString(KEY_CONTACT, user.getContact());
            if (user.getAvatarUrl() != null) editor.putString(KEY_AVATAR_URL, user.getAvatarUrl());
        }
        editor.apply();
    }

    /** Сохранённый пользователь (может понадобиться экрану профиля). */
    @Nullable
    public UserResponse getUser() {
        if (!hasToken()) return null;
        Long id = prefs.contains(KEY_USER_ID) ? prefs.getLong(KEY_USER_ID, 0L) : null;
        return new UserResponse(
                id,
                prefs.getString(KEY_USERNAME, null),
                prefs.getString(KEY_CONTACT, null),
                prefs.getString(KEY_AVATAR_URL, null)
        );
    }

    public void clear() {
        prefs.edit().clear().apply();
    }

    /** Событие «сессия больше не действительна» для MainActivity. */
    public LiveData<Boolean> getUnauthorizedEvent() {
        return unauthorizedEvent;
    }

    /**
     * Вызывается из интерсептора при ответе 401 на запрос с токеном.
     * postValue — потому что интерсептор работает не в главном потоке.
     */
    void handleUnauthorized() {
        clear();
        unauthorizedEvent.postValue(true);
    }

    /** MainActivity уже показала экран входа и сбросила событие. */
    public void consumeUnauthorized() {
        unauthorizedEvent.postValue(false);
    }
}
