package com.byventure.app.data.remote.dto.request;

import java.time.LocalDate;
import java.time.LocalTime;

/** Тело запроса POST /api/v1/travels/{travelId}/events. */
public final class CreateEventRequest {

    private final String title;
    private final String address;
    private final LocalDate eventDate;
    private final LocalTime eventTime;

    public CreateEventRequest(String title, String address, LocalDate eventDate, LocalTime eventTime) {
        this.title = title;
        this.address = address;
        this.eventDate = eventDate;
        this.eventTime = eventTime;
    }
}
