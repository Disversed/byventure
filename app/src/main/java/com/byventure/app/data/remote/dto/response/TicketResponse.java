package com.byventure.app.data.remote.dto.response;

import java.time.LocalDate;
import java.time.LocalTime;

/** Ответ GET /api/v1/travels/{travelId}/tickets. */
public final class TicketResponse {

    private Long id;
    private Long travelId;
    private Integer categoryId;
    private String categoryCode;
    private String categoryName;
    private String type;
    private String title;
    private LocalDate ticketDate;
    private String fromAddress;
    private LocalTime fromTime;
    private String toAddress;
    private LocalTime toTime;

    public Long getId() { return id; }
    public Long getTravelId() { return travelId; }
    public Integer getCategoryId() { return categoryId; }
    public String getCategoryCode() { return categoryCode; }
    public String getCategoryName() { return categoryName; }
    public String getType() { return type; }
    public String getTitle() { return title; }
    public LocalDate getTicketDate() { return ticketDate; }
    public String getFromAddress() { return fromAddress; }
    public LocalTime getFromTime() { return fromTime; }
    public String getToAddress() { return toAddress; }
    public LocalTime getToTime() { return toTime; }
}
