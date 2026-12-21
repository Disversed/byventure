package com.byventure.app.data.remote.dto.response;

import java.time.LocalDate;
import java.time.LocalTime;

/** Ответ GET /api/v1/travels/{travelId}/events. */
public final class EventResponse {

    private Long id;
    private Long travelId;
    private String title;
    private String address;
    private LocalDate eventDate;
    private LocalTime eventTime;

    public Long getId() { return id; }
    public Long getTravelId() { return travelId; }
    public String getTitle() { return title; }
    public String getAddress() { return address; }
    public LocalDate getEventDate() { return eventDate; }
    public LocalTime getEventTime() { return eventTime; }
}
