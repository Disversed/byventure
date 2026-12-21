package com.byventure.app.ui.trip.details;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import com.byventure.app.data.remote.ApiClient;
import com.byventure.app.data.remote.dto.response.EventResponse;
import com.byventure.app.data.remote.dto.response.TicketResponse;
import com.byventure.app.ui.trip.details.TripDetailModels.EventRow;
import com.byventure.app.ui.trip.details.TripDetailModels.RouteRow;
import com.byventure.app.ui.trip.details.TripDetailModels.TicketRow;

import org.junit.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class TripDetailMapperTest {

    private static final String FALLBACK = "Без названия";

    @Test
    public void emptyOrNullListsProduceEmptyRows() {
        assertTrue(TripDetailMapper.buildEventRows(null, FALLBACK).isEmpty());
        assertTrue(TripDetailMapper.buildEventRows(Collections.emptyList(), FALLBACK).isEmpty());
        assertTrue(TripDetailMapper.buildTicketRows(null, FALLBACK).isEmpty());
        assertTrue(TripDetailMapper.buildTicketRows(Collections.emptyList(), FALLBACK).isEmpty());
        assertTrue(TripDetailMapper.buildRouteRows(
                Collections.emptyList(), Collections.emptyList(), FALLBACK).isEmpty());
        assertTrue(TripDetailMapper.buildRouteRows(null, null, FALLBACK).isEmpty());
    }

    @Test
    public void eventsAreSortedAndOptionalFieldsStayNull() {
        String json = "["
                + "{\"id\":2,\"travelId\":34,\"title\":\"   \",\"address\":null,"
                + "\"eventDate\":\"2026-11-20\",\"eventTime\":null},"
                + "{\"id\":1,\"travelId\":34,\"title\":\" Крепость \",\"address\":\" ул. Ленина \","
                + "\"eventDate\":\"2026-11-19\",\"eventTime\":\"10:00:00\"}"
                + "]";
        EventResponse[] dtos = ApiClient.gson().fromJson(json, EventResponse[].class);
        List<EventRow> rows = TripDetailMapper.buildEventRows(Arrays.asList(dtos), FALLBACK);

        assertEquals(4, rows.size());
        assertTrue(rows.get(0) instanceof EventRow.DateHeader);
        assertEquals(LocalDate.of(2026, 11, 19), ((EventRow.DateHeader) rows.get(0)).date);

        EventRow.Item first = (EventRow.Item) rows.get(1);
        assertEquals("Крепость", first.event.title);
        assertEquals("ул. Ленина", first.event.address);
        assertEquals(LocalTime.of(10, 0), first.event.time);

        assertTrue(rows.get(2) instanceof EventRow.DateHeader);
        EventRow.Item second = (EventRow.Item) rows.get(3);
        assertEquals(FALLBACK, second.event.title);
        assertNull(second.event.address);
        assertNull(second.event.time);
    }

    @Test
    public void ticketsAreSortedAndMissingOptionalFieldsAreSafe() {
        String json = "["
                + "{\"id\":2,\"travelId\":35,\"categoryId\":1,\"categoryCode\":\"HOUSING\","
                + "\"categoryName\":\"Жилье\",\"type\":\"BOOKING\",\"title\":\"Отель\","
                + "\"ticketDate\":\"2026-12-04\",\"fromAddress\":\"ул. Мостовая, 35\","
                + "\"fromTime\":\"14:00:00\",\"toAddress\":null,\"toTime\":null},"
                + "{\"id\":1,\"travelId\":35,\"categoryId\":3,\"categoryCode\":\"TICKETS\","
                + "\"categoryName\":\"Билеты\",\"type\":\"TRANSPORT_TICKET\",\"title\":\"Автобус\","
                + "\"ticketDate\":\"2026-12-04\",\"fromAddress\":\"Автовокзал\","
                + "\"fromTime\":\"08:00:00\",\"toAddress\":null,\"toTime\":null}"
                + "]";
        TicketResponse[] dtos = ApiClient.gson().fromJson(json, TicketResponse[].class);
        List<TicketRow> rows = TripDetailMapper.buildTicketRows(Arrays.asList(dtos), FALLBACK);

        assertEquals(3, rows.size());
        TicketRow.Item transport = (TicketRow.Item) rows.get(1);
        assertEquals("Автобус", transport.ticket.title);
        assertTrue(transport.ticket.isTransport());
        assertNull(transport.ticket.toAddress);
        assertNull(transport.ticket.toTime);

        TicketRow.Item booking = (TicketRow.Item) rows.get(2);
        assertEquals("Отель", booking.ticket.title);
        assertFalse(booking.ticket.isTransport());
        assertNull(booking.ticket.toAddress);
        assertEquals("ул. Мостовая, 35", booking.ticket.fromAddress);
    }

    @Test
    public void routeCombinesEventsAndTicketsChronologicallyByDate() {
        String eventsJson = "["
                + "{\"id\":1,\"travelId\":34,\"title\":\"Событие A\",\"address\":null,"
                + "\"eventDate\":\"2026-11-19\",\"eventTime\":\"10:00:00\"},"
                + "{\"id\":4,\"travelId\":34,\"title\":\"Событие B\",\"address\":\"Адрес B\","
                + "\"eventDate\":\"2026-11-20\",\"eventTime\":null}"
                + "]";
        String ticketsJson = "["
                + "{\"id\":2,\"travelId\":34,\"categoryId\":3,\"categoryCode\":\"TICKETS\","
                + "\"categoryName\":\"Билеты\",\"type\":\"TRANSPORT_TICKET\",\"title\":\"Поезд\","
                + "\"ticketDate\":\"2026-11-19\",\"fromAddress\":\"Минск\","
                + "\"fromTime\":\"09:00:00\",\"toAddress\":\"Брест\",\"toTime\":\"11:10:00\"},"
                + "{\"id\":3,\"travelId\":34,\"categoryId\":1,\"categoryCode\":\"HOUSING\","
                + "\"categoryName\":\"Жилье\",\"type\":\"BOOKING\",\"title\":\"Бронь\","
                + "\"ticketDate\":\"2026-11-19\",\"fromAddress\":\"ул. Ленина, 2\","
                + "\"fromTime\":null,\"toAddress\":null,\"toTime\":null}"
                + "]";
        List<EventResponse> events = Arrays.asList(
                ApiClient.gson().fromJson(eventsJson, EventResponse[].class));
        List<TicketResponse> tickets = Arrays.asList(
                ApiClient.gson().fromJson(ticketsJson, TicketResponse[].class));

        List<RouteRow> rows = TripDetailMapper.buildRouteRows(events, tickets, FALLBACK);

        assertEquals(6, rows.size());
        assertTrue(rows.get(0) instanceof RouteRow.DateHeader);

        RouteRow.Point train = (RouteRow.Point) rows.get(1);
        assertEquals("Поезд", train.title);
        assertEquals("Минск — Брест", train.subtitle);
        assertTrue(train.first);
        assertFalse(train.last);

        RouteRow.Point event = (RouteRow.Point) rows.get(2);
        assertEquals("Событие A", event.title);
        assertNull(event.subtitle);
        assertFalse(event.first);
        assertFalse(event.last);

        RouteRow.Point booking = (RouteRow.Point) rows.get(3);
        assertEquals("Бронь", booking.title);
        assertEquals("ул. Ленина, 2", booking.subtitle);
        assertNull(booking.time);
        assertFalse(booking.first);
        assertTrue(booking.last);

        assertTrue(rows.get(4) instanceof RouteRow.DateHeader);
        RouteRow.Point secondDay = (RouteRow.Point) rows.get(5);
        assertEquals("Событие B", secondDay.title);
        assertEquals("Адрес B", secondDay.subtitle);
        assertNull(secondDay.time);
        assertTrue(secondDay.first);
        assertTrue(secondDay.last);
    }

    @Test
    public void amountFormattingUsesServerCurrencyAndNeverPrintsNull() {
        assertEquals("611 Br", TripDetailFormat.formatAmount(new BigDecimal("611.00"), "BYN"));
        assertEquals("92.5 Br", TripDetailFormat.formatAmount(new BigDecimal("92.50"), "BYN"));
        assertEquals("150", TripDetailFormat.formatAmount(new BigDecimal("150.00"), null));
        assertEquals("150 USD", TripDetailFormat.formatAmount(new BigDecimal("150"), "USD"));
        assertEquals("0 Br", TripDetailFormat.formatAmount(null, "BYN"));
        assertEquals("0", TripDetailFormat.formatAmount(null, "  "));
        assertNull(TripDetailFormat.trimmedOrNull("   "));
        assertEquals("abc", TripDetailFormat.trimmedOrNull(" abc "));
        assertEquals("fallback", TripDetailFormat.textOr("  ", "fallback"));
    }
}
