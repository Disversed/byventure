package com.byventure.app.data.remote.dto.request;

/** Тело запроса POST /api/v1/auth/register. */
public final class RegisterRequest {

    private final String username;
    private final String contact;
    private final String password;

    public RegisterRequest(String username, String contact, String password) {
        this.username = username;
        this.contact = contact;
        this.password = password;
    }
}
