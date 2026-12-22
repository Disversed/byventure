package com.byventure.app.data.remote.dto.request;

/** Тело запроса POST /api/v1/archived: id путешествия для добавления в архив. */
public final class CreateArchivedRequest {
    private final Long travelId;

    public CreateArchivedRequest(Long travelId) {
        this.travelId = travelId;
    }

    public Long getTravelId() {
        return travelId;
    }
}
