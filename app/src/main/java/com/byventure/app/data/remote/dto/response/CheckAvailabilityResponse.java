package com.byventure.app.data.remote.dto.response;

/** Ответ /api/v1/auth/check-availability. */
public final class CheckAvailabilityResponse {

    private boolean usernameAvailable;
    private boolean contactAvailable;

    public boolean isUsernameAvailable() { return usernameAvailable; }
    public boolean isContactAvailable() { return contactAvailable; }
}
