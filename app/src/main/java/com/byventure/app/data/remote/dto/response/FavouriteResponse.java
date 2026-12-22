package com.byventure.app.data.remote.dto.response;

/** Ответ GET /api/v1/favourites/user/{userId} и POST /api/v1/favourites. */
public final class FavouriteResponse {

    private Long userId;
    private Long publicationId;
    private String addedAt;

    public Long getUserId() { return userId; }
    public Long getPublicationId() { return publicationId; }
    public String getAddedAt() { return addedAt; }
}
