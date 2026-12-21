package com.byventure.app.ui.trip.details;

import androidx.annotation.Nullable;

import com.byventure.app.data.remote.dto.response.EventResponse;
import com.byventure.app.data.remote.dto.response.TicketResponse;
import com.byventure.app.ui.trip.details.TripDetailModels.EventItem;
import com.byventure.app.ui.trip.details.TripDetailModels.EventRow;
import com.byventure.app.ui.trip.details.TripDetailModels.RouteRow;
import com.byventure.app.ui.trip.details.TripDetailModels.TicketItem;
import com.byventure.app.ui.trip.details.TripDetailModels.TicketRow;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/** Преобразование DTO сервера в UI-модели вкладок архивной поездки. */
public final class TripDetailMapper {

    private TripDetailMapper() {
    }

    public static List<EventRow> buildEventRows(@Nullable List<EventResponse> responses,
                                                String fallbackTitle) {
        List<EventItem> items = mapEvents(responses, fallbackTitle);
        Collections.sort(items, new Comparator<EventItem>() {
            @Override
            public int compare(EventItem a, EventItem b) {
                int byDate = a.date.compareTo(b.date);
                if (byDate != 0) return byDate;
                int byTime = compareTime(a.time, b.time);
                if (byTime != 0) return byTime;
                return a.id.compareTo(b.id);
            }
        });

        List<EventRow> rows = new ArrayList<>();
        LocalDate currentDay = null;
        for (EventItem item : items) {
            if (!item.date.equals(currentDay)) {
                currentDay = item.date;
                rows.add(new EventRow.DateHeader(currentDay));
            }
            rows.add(new EventRow.Item(item));
        }
        return rows;
    }

    public static List<TicketRow> buildTicketRows(@Nullable List<TicketResponse> responses,
                                                  String fallbackTitle) {
        List<TicketItem> items = mapTickets(responses, fallbackTitle);
        Collections.sort(items, new Comparator<TicketItem>() {
            @Override
            public int compare(TicketItem a, TicketItem b) {
                int byDate = a.date.compareTo(b.date);
                if (byDate != 0) return byDate;
                int byTime = compareTime(a.fromTime, b.fromTime);
                if (byTime != 0) return byTime;
                return a.id.compareTo(b.id);
            }
        });

        List<TicketRow> rows = new ArrayList<>();
        LocalDate currentDay = null;
        for (TicketItem item : items) {
            if (!item.date.equals(currentDay)) {
                currentDay = item.date;
                rows.add(new TicketRow.DateHeader(currentDay));
            }
            rows.add(new TicketRow.Item(item));
        }
        return rows;
    }

    public static List<RouteRow> buildRouteRows(@Nullable List<EventResponse> events,
                                                @Nullable List<TicketResponse> tickets,
                                                String fallbackTitle) {
        List<RoutePointData> points = new ArrayList<>();
        for (EventItem event : mapEvents(events, fallbackTitle)) {
            points.add(new RoutePointData(
                    "event_" + event.id,
                    event.date,
                    event.time,
                    event.title,
                    event.address
            ));
        }
        for (TicketItem ticket : mapTickets(tickets, fallbackTitle)) {
            String subtitle;
            if (ticket.isTransport()) {
                if (TripDetailFormat.hasText(ticket.fromAddress)
                        && TripDetailFormat.hasText(ticket.toAddress)) {
                    subtitle = ticket.fromAddress + " — " + ticket.toAddress;
                } else if (TripDetailFormat.hasText(ticket.fromAddress)) {
                    subtitle = ticket.fromAddress;
                } else {
                    subtitle = ticket.toAddress;
                }
            } else {
                subtitle = ticket.fromAddress;
            }
            points.add(new RoutePointData(
                    "ticket_" + ticket.id,
                    ticket.date,
                    ticket.fromTime,
                    ticket.title,
                    subtitle
            ));
        }

        Collections.sort(points, new Comparator<RoutePointData>() {
            @Override
            public int compare(RoutePointData a, RoutePointData b) {
                int byDate = a.date.compareTo(b.date);
                if (byDate != 0) return byDate;
                int byTime = compareTime(a.time, b.time);
                if (byTime != 0) return byTime;
                return a.id.compareTo(b.id);
            }
        });

        List<RouteRow> rows = new ArrayList<>();
        int index = 0;
        while (index < points.size()) {
            LocalDate day = points.get(index).date;
            int end = index;
            while (end < points.size() && points.get(end).date.equals(day)) {
                end++;
            }
            rows.add(new RouteRow.DateHeader(day));
            for (int i = index; i < end; i++) {
                RoutePointData point = points.get(i);
                rows.add(new RouteRow.Point(
                        point.id,
                        point.title,
                        point.subtitle,
                        point.time,
                        i == index,
                        i == end - 1
                ));
            }
            index = end;
        }
        return rows;
    }

    private static List<EventItem> mapEvents(@Nullable List<EventResponse> responses,
                                             String fallbackTitle) {
        List<EventItem> result = new ArrayList<>();
        if (responses == null) return result;
        int index = 0;
        for (EventResponse dto : responses) {
            index++;
            if (dto == null || dto.getEventDate() == null) continue;
            String id = dto.getId() != null ? String.valueOf(dto.getId()) : "event_" + index;
            result.add(new EventItem(
                    id,
                    TripDetailFormat.textOr(dto.getTitle(), fallbackTitle),
                    TripDetailFormat.trimmedOrNull(dto.getAddress()),
                    dto.getEventDate(),
                    dto.getEventTime()
            ));
        }
        return result;
    }

    private static List<TicketItem> mapTickets(@Nullable List<TicketResponse> responses,
                                               String fallbackTitle) {
        List<TicketItem> result = new ArrayList<>();
        if (responses == null) return result;
        int index = 0;
        for (TicketResponse dto : responses) {
            index++;
            if (dto == null || dto.getTicketDate() == null) continue;
            String id = dto.getId() != null ? String.valueOf(dto.getId()) : "ticket_" + index;
            result.add(new TicketItem(
                    id,
                    TripDetailFormat.textOr(dto.getTitle(), fallbackTitle),
                    TripDetailFormat.trimmedOrNull(dto.getType()),
                    TripDetailFormat.trimmedOrNull(dto.getCategoryCode()),
                    TripDetailFormat.trimmedOrNull(dto.getCategoryName()),
                    dto.getTicketDate(),
                    TripDetailFormat.trimmedOrNull(dto.getFromAddress()),
                    dto.getFromTime(),
                    TripDetailFormat.trimmedOrNull(dto.getToAddress()),
                    dto.getToTime()
            ));
        }
        return result;
    }

    private static int compareTime(@Nullable LocalTime a, @Nullable LocalTime b) {
        if (a == null && b == null) return 0;
        if (a == null) return 1;
        if (b == null) return -1;
        return a.compareTo(b);
    }

    private static final class RoutePointData {
        final String id;
        final LocalDate date;
        @Nullable final LocalTime time;
        final String title;
        @Nullable final String subtitle;

        RoutePointData(String id, LocalDate date, @Nullable LocalTime time,
                       String title, @Nullable String subtitle) {
            this.id = id;
            this.date = date;
            this.time = time;
            this.title = title;
            this.subtitle = subtitle;
        }
    }
}
