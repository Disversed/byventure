package com.byventure.app.data.remote.dto.request;

/** Тело запроса POST /api/v1/auth/login. */
public final class LoginRequest {

    private final String username;
    private final String password;

    public LoginRequest(String username, String password) {
        this.username = username;
        this.password = password;
    }
}
