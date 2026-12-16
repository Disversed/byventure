package com.byventure.app.data.remote.dto.request;

import java.time.LocalDate;

/** Тело запроса PUT /api/v1/travels/{travelId}. */
public final class UpdateTravelRequest {

    private final String title;
    private final LocalDate startDate;
    private final LocalDate endDate;

    public UpdateTravelRequest(String title, LocalDate startDate, LocalDate endDate) {
        this.title = title;
        this.startDate = startDate;
        this.endDate = endDate;
    }
}
