package com.byventure.app.data.remote.dto.request;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * Тело запроса POST /api/v1/travels/with-plan.
 * Сервер создаёт поездку, бюджет, события и билеты одной транзакцией.
 */
public final class CreateTravelPlanRequest {

    private final String title;
    private final LocalDate startDate;
    private final LocalDate endDate;
    private final Budget budget;
    private final List<Event> events;
    private final List<Ticket> tickets;

    public CreateTravelPlanRequest(String title,
                                   LocalDate startDate,
                                   LocalDate endDate,
                                   Budget budget,
                                   List<Event> events,
                                   List<Ticket> tickets) {
        this.title = title;
        this.startDate = startDate;
        this.endDate = endDate;
        this.budget = budget;
        this.events = events;
        this.tickets = tickets;
    }

    public static final class Budget {
        private final BigDecimal totalAmount;
        private final String currency;
        private final List<Integer> categoryIds;

        public Budget(BigDecimal totalAmount, String currency, List<Integer> categoryIds) {
            this.totalAmount = totalAmount;
            this.currency = currency;
            this.categoryIds = categoryIds;
        }
    }

    public static final class Event {
        private final String title;
        private final String address;
        private final LocalDate eventDate;
        private final LocalTime eventTime;

        public Event(String title, String address, LocalDate eventDate, LocalTime eventTime) {
            this.title = title;
            this.address = address;
            this.eventDate = eventDate;
            this.eventTime = eventTime;
        }
    }

    public static final class Ticket {
        /** BOOKING или TRANSPORT_TICKET. */
        private final String type;
        private final Integer categoryId;
        private final String title;
        private final LocalDate ticketDate;
        private final String fromAddress;
        private final LocalTime fromTime;
        private final String toAddress;
        private final LocalTime toTime;

        public Ticket(String type,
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
}
