package com.byventure.app.data.remote.dto.response;

/** Ответ GET /api/v1/archived/user/{userId} и POST /api/v1/archived. */
public class ArchivedResponse {

    private Long userId;
    private Long travelId;

    public Long getUserId() {
        return userId;
    }

    public Long getTravelId() {
        return travelId;
    }
}
