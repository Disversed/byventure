package com.byventure.app.data.remote.dto.request;

import java.time.LocalDate;
import java.time.LocalTime;

/** Тело запроса PUT /api/v1/travels/{travelId}/tickets/{ticketId}. */
public final class UpdateTicketRequest {

    private final String type;
    private final Integer categoryId;
    private final String title;
    private final LocalDate ticketDate;
    private final String fromAddress;
    private final LocalTime fromTime;
    private final String toAddress;
    private final LocalTime toTime;

    public UpdateTicketRequest(String type,
                               Integer categoryId,
                               String title,
                               LocalDate ticketDate,
                               String fromAddress,
                               LocalTime fromTime,
                               String toAddress,
                               LocalTime toTime) {
        this.type = type;
        this.categoryId = categoryId;
        this.title = title;
        this.ticketDate = ticketDate;
        this.fromAddress = fromAddress;
        this.fromTime = fromTime;
        this.toAddress = toAddress;
        this.toTime = toTime;
    }
}
