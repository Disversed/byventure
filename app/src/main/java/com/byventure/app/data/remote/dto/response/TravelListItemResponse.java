package com.byventure.app.data.remote.dto.response;

import java.time.LocalDate;

/** Элемент ответа GET /api/v1/travels (список поездок пользователя). */
public final class TravelListItemResponse {

    private Long id;
    private String title;
    private LocalDate startDate;
    private LocalDate endDate;
    private long durationDays;

    public Long getId() { return id; }
    public String getTitle() { return title; }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getEndDate() { return endDate; }
    public long getDurationDays() { return durationDays; }
}
