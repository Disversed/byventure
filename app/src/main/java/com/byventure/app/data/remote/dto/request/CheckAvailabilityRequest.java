package com.byventure.app.data.remote.dto.request;

/** Тело запроса POST /api/v1/auth/check-availability. */
public final class CheckAvailabilityRequest {

    private final String username;
    private final String contact;

    public CheckAvailabilityRequest(String username, String contact) {
        this.username = username;
        this.contact = contact;
    }
}
