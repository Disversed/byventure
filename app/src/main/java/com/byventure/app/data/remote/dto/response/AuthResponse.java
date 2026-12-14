package com.byventure.app.data.remote.dto.response;

/** Ответ /api/v1/auth/login и /api/v1/auth/register. */
public final class AuthResponse {

    private String token;
    private String tokenType;
    private UserResponse user;

    public String getToken() { return token; }
    public String getTokenType() { return tokenType; }
    public UserResponse getUser() { return user; }
}
