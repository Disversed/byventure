package com.byventure.app.ui.trip.details;

import androidx.annotation.Nullable;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Objects;

/** UI-модели вкладок архивной поездки. */
public final class TripDetailModels {

    private TripDetailModels() {
    }

    public static final class EventItem {
        public final String id;
        public final String title;
        @Nullable public final String address;
        public final LocalDate date;
        @Nullable public final LocalTime time;

        public EventItem(String id, String title, @Nullable String address,
                         LocalDate date, @Nullable LocalTime time) {
            this.id = id;
            this.title = title;
            this.address = address;
            this.date = date;
            this.time = time;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof EventItem)) return false;
            EventItem that = (EventItem) o;
            return id.equals(that.id) && title.equals(that.title)
                    && Objects.equals(address, that.address)
                    && date.equals(that.date) && Objects.equals(time, that.time);
        }

        @Override
        public int hashCode() {
            return Objects.hash(id, title, address, date, time);
        }
    }

    public static final class TicketItem {
        public final String id;
        public final String title;
        @Nullable public final String type;
        @Nullable public final String categoryCode;
        @Nullable public final String categoryName;
        public final LocalDate date;
        @Nullable public final String fromAddress;
        @Nullable public final LocalTime fromTime;
        @Nullable public final String toAddress;
        @Nullable public final LocalTime toTime;

        public TicketItem(String id, String title, @Nullable String type,
                          @Nullable String categoryCode, @Nullable String categoryName,
                          LocalDate date, @Nullable String fromAddress, @Nullable LocalTime fromTime,
                          @Nullable String toAddress, @Nullable LocalTime toTime) {
            this.id = id;
            this.title = title;
            this.type = type;
            this.categoryCode = categoryCode;
            this.categoryName = categoryName;
            this.date = date;
            this.fromAddress = fromAddress;
            this.fromTime = fromTime;
            this.toAddress = toAddress;
            this.toTime = toTime;
        }

        public boolean isTransport() {
            return "TRANSPORT_TICKET".equalsIgnoreCase(type);
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof TicketItem)) return false;
            TicketItem that = (TicketItem) o;
            return id.equals(that.id) && title.equals(that.title)
                    && Objects.equals(type, that.type)
                    && Objects.equals(categoryCode, that.categoryCode)
                    && Objects.equals(categoryName, that.categoryName)
                    && date.equals(that.date)
                    && Objects.equals(fromAddress, that.fromAddress)
                    && Objects.equals(fromTime, that.fromTime)
                    && Objects.equals(toAddress, that.toAddress)
                    && Objects.equals(toTime, that.toTime);
        }

        @Override
        public int hashCode() {
            return Objects.hash(id, title, type, categoryCode, categoryName, date,
                    fromAddress, fromTime, toAddress, toTime);
        }
    }

    /** Строка вкладки «Маршрут»: заголовок даты или точка таймлайна. */
    public static abstract class RouteRow {
        public static final int TYPE_HEADER = 0;
        public static final int TYPE_POINT = 1;

        public abstract int getType();
        public abstract String getKey();

        public static final class DateHeader extends RouteRow {
            public final LocalDate date;

            public DateHeader(LocalDate date) {
                this.date = date;
            }

            @Override public int getType() { return TYPE_HEADER; }
            @Override public String getKey() { return "route_header_" + date; }
        }

        public static final class Point extends RouteRow {
            public final String id;
            public final String title;
            @Nullable public final String subtitle;
            @Nullable public final LocalTime time;
            public final boolean first;
            public final boolean last;

            public Point(String id, String title, @Nullable String subtitle,
                         @Nullable LocalTime time, boolean first, boolean last) {
                this.id = id;
                this.title = title;
                this.subtitle = subtitle;
                this.time = time;
                this.first = first;
                this.last = last;
            }

            @Override public int getType() { return TYPE_POINT; }
            @Override public String getKey() { return "route_point_" + id; }

            @Override
            public boolean equals(Object o) {
                if (this == o) return true;
                if (!(o instanceof Point)) return false;
                Point p = (Point) o;
                return first == p.first && last == p.last
                        && id.equals(p.id) && title.equals(p.title)
                        && Objects.equals(subtitle, p.subtitle)
                        && Objects.equals(time, p.time);
            }

            @Override
            public int hashCode() {
                return Objects.hash(id, title, subtitle, time, first, last);
            }
        }
    }

    /** Строка вкладки «События». */
    public static abstract class EventRow {
        public static final int TYPE_HEADER = 0;
        public static final int TYPE_ITEM = 1;

        public abstract int getType();
        public abstract String getKey();

        public static final class DateHeader extends EventRow {
            public final LocalDate date;

            public DateHeader(LocalDate date) {
                this.date = date;
            }

            @Override public int getType() { return TYPE_HEADER; }
            @Override public String getKey() { return "event_header_" + date; }
        }

        public static final class Item extends EventRow {
            public final EventItem event;

            public Item(EventItem event) {
                this.event = event;
            }

            @Override public int getType() { return TYPE_ITEM; }
            @Override public String getKey() { return "event_item_" + event.id; }
        }
    }

    /** Строка вкладки «Билеты». */
    public static abstract class TicketRow {
        public static final int TYPE_HEADER = 0;
        public static final int TYPE_ITEM = 1;

        public abstract int getType();
        public abstract String getKey();

        public static final class DateHeader extends TicketRow {
            public final LocalDate date;

            public DateHeader(LocalDate date) {
                this.date = date;
            }

            @Override public int getType() { return TYPE_HEADER; }
            @Override public String getKey() { return "ticket_header_" + date; }
        }

        public static final class Item extends TicketRow {
            public final TicketItem ticket;

            public Item(TicketItem ticket) {
                this.ticket = ticket;
            }

            @Override public int getType() { return TYPE_ITEM; }
            @Override public String getKey() { return "ticket_item_" + ticket.id; }
        }
    }

}
