package com.byventure.app.data.remote.dto.response;

import androidx.annotation.Nullable;

/** Пользователь, которого возвращает сервер. */
public final class UserResponse {

    private Long id;
    private String username;
    private String contact;
    private String avatarUrl;

    public UserResponse() {
    }

    public UserResponse(@Nullable Long id,
                        @Nullable String username,
                        @Nullable String contact,
                        @Nullable String avatarUrl) {
        this.id = id;
        this.username = username;
        this.contact = contact;
        this.avatarUrl = avatarUrl;
    }

    @Nullable public Long getId() { return id; }
    @Nullable public String getUsername() { return username; }
    @Nullable public String getContact() { return contact; }
    @Nullable public String getAvatarUrl() { return avatarUrl; }
}
