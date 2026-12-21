package com.byventure.app.data.remote.dto.request;

public final class CreateArchivedRequest {
    private final Long travelId;

    public CreateArchivedRequest(Long travelId) {
        this.travelId = travelId;
    }

    public Long getTravelId() {
        return travelId;
    }
}
