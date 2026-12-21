package com.byventure.app.data.remote.dto.request;

/** Тело POST /api/v1/favourites. */
public final class CreateFavouriteRequest {

    private final Long publicationId;

    public CreateFavouriteRequest(Long publicationId) {
        this.publicationId = publicationId;
    }

    public Long getPublicationId() {
        return publicationId;
    }
}
