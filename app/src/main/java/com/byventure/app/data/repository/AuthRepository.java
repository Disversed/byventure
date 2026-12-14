package com.byventure.app.data.repository;

import android.content.Context;

import com.byventure.app.data.remote.ApiCallback;
import com.byventure.app.data.remote.ApiCalls;
import com.byventure.app.data.remote.ApiClient;
import com.byventure.app.data.remote.ApiError;
import com.byventure.app.data.remote.SessionManager;
import com.byventure.app.data.remote.api.ByVentureApi;
import com.byventure.app.data.remote.dto.request.CheckAvailabilityRequest;
import com.byventure.app.data.remote.dto.request.LoginRequest;
import com.byventure.app.data.remote.dto.request.RegisterRequest;
import com.byventure.app.data.remote.dto.response.AuthResponse;
import com.byventure.app.data.remote.dto.response.CheckAvailabilityResponse;
import com.byventure.app.data.remote.dto.response.UserResponse;

/**
 * Регистрация, вход и проверка занятости логина/контакта.
 * При успешном входе/регистрации сразу сохраняет токен и пользователя.
 */
public final class AuthRepository {

    private final ByVentureApi api;
    private final SessionManager sessionManager;

    public AuthRepository(Context context) {
        ApiClient client = ApiClient.get(context);
        api = client.api();
        sessionManager = client.sessionManager();
    }

    public boolean isLoggedIn() {
        return sessionManager.hasToken();
    }

    public void login(String username, String password, final ApiCallback<UserResponse> callback) {
        ApiCalls.enqueue(api.login(new LoginRequest(username, password)),
                new SessionSavingCallback(callback));
    }

    public void register(String username,
                         String contact,
                         String password,
                         final ApiCallback<UserResponse> callback) {
        ApiCalls.enqueue(api.register(new RegisterRequest(username, contact, password)),
                new SessionSavingCallback(callback));
    }

    public void checkAvailability(String username,
                                  String contact,
                                  ApiCallback<CheckAvailabilityResponse> callback) {
        ApiCalls.enqueue(api.checkAvailability(new CheckAvailabilityRequest(username, contact)),
                callback);
    }

    /** Сохраняет сессию до того, как успех уйдёт во ViewModel. */
    private final class SessionSavingCallback implements ApiCallback<AuthResponse> {

        private final ApiCallback<UserResponse> target;

        private SessionSavingCallback(ApiCallback<UserResponse> target) {
            this.target = target;
        }

        @Override
        public void onSuccess(AuthResponse data) {
            if (data == null || data.getToken() == null || data.getToken().isEmpty()) {
                target.onError(ApiError.local("Сервер не вернул токен авторизации"));
                return;
            }
            sessionManager.saveSession(data);
            target.onSuccess(data.getUser());
        }

        @Override
        public void onError(ApiError error) {
            target.onError(error);
        }
    }
}
