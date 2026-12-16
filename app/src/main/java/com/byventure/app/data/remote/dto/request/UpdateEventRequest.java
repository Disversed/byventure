package com.byventure.app.data.remote.dto.request;

import java.time.LocalDate;
import java.time.LocalTime;

/** Тело запроса PUT /api/v1/travels/{travelId}/events/{eventId}. */
public final class UpdateEventRequest {

    private final String title;
    private final String address;
    private final LocalDate eventDate;
    private final LocalTime eventTime;

    public UpdateEventRequest(String title, String address, LocalDate eventDate, LocalTime eventTime) {
        this.title = title;
        this.address = address;
        this.eventDate = eventDate;
        this.eventTime = eventTime;
    }
}
