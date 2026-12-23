package com.byventure.app.data.remote.dto.request;

public final class UpdateProfileRequest {

    private final String displayName;
    private final String avatarUrl;

    public UpdateProfileRequest(String displayName, String avatarUrl) {
        this.displayName = displayName;
        this.avatarUrl = avatarUrl;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getAvatarUrl() {
        return avatarUrl;
    }
}
