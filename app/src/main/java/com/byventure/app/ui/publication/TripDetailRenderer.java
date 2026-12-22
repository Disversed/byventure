package com.byventure.app.ui.publication;

import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.Nullable;

import com.byventure.app.R;
import com.byventure.app.data.remote.dto.response.EventResponse;
import com.byventure.app.data.remote.dto.response.TicketResponse;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/** Отображение событий и билетов поездки на новых экранах вне пакета trip. */
public final class TripDetailRenderer {

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("d MMMM yyyy", new Locale("ru"));
    private static final DateTimeFormatter TIME_FORMAT =
            DateTimeFormatter.ofPattern("HH:mm");

    private TripDetailRenderer() {
    }

    public static String textOr(@Nullable String value, String fallback) {
        return value == null || value.trim().isEmpty() ? fallback : value.trim();
    }

    public static String formatDates(@Nullable LocalDate startDate, @Nullable LocalDate endDate) {
        if (startDate == null || endDate == null) {
            return "";
        }
        return startDate.format(DATE_FORMAT) + " — " + endDate.format(DATE_FORMAT);
    }

    /** Заполняет контейнер строками событий и показывает заглушку, если событий нет. */
    public static void renderEvents(LinearLayout container,
                                    TextView emptyView,
                                    @Nullable List<EventResponse> events) {
        container.removeAllViews();
        int count = 0;
        if (events != null) {
            for (EventResponse event : events) {
                if (event == null) {
                    continue;
                }
                addRow(container,
                        textOr(event.getTitle(), container.getContext().getString(R.string.profile_untitled)),
                        buildEventSubtitle(container, event));
                count++;
            }
        }
        emptyView.setVisibility(count == 0 ? View.VISIBLE : View.GONE);
    }

    /** Заполняет контейнер строками билетов и броней и показывает заглушку при пустом списке. */
    public static void renderTickets(LinearLayout container,
                                     TextView emptyView,
                                     @Nullable List<TicketResponse> tickets) {
        container.removeAllViews();
        int count = 0;
        if (tickets != null) {
            for (TicketResponse ticket : tickets) {
                if (ticket == null) {
                    continue;
                }
                addRow(container,
                        textOr(ticket.getTitle(), container.getContext().getString(R.string.profile_untitled)),
                        buildTicketSubtitle(container, ticket));
                count++;
            }
        }
        emptyView.setVisibility(count == 0 ? View.VISIBLE : View.GONE);
    }

    private static void addRow(LinearLayout container, String title, @Nullable String subtitle) {
        View row = LayoutInflater.from(container.getContext())
                .inflate(R.layout.item_detail_row, container, false);
        TextView titleView = row.findViewById(R.id.tvDetailRowTitle);
        TextView subtitleView = row.findViewById(R.id.tvDetailRowSubtitle);
        titleView.setText(title);
        if (subtitle == null || subtitle.trim().isEmpty()) {
            subtitleView.setVisibility(View.GONE);
        } else {
            subtitleView.setText(subtitle);
            subtitleView.setVisibility(View.VISIBLE);
        }
        container.addView(row);
    }

    private static String buildEventSubtitle(LinearLayout container, EventResponse event) {
        StringBuilder builder = new StringBuilder();
        if (event.getEventDate() != null) {
            builder.append(event.getEventDate().format(DATE_FORMAT));
        }
        if (event.getEventTime() != null) {
            appendPart(builder, formatTime(event.getEventTime()));
        }
        if (event.getAddress() != null && !event.getAddress().trim().isEmpty()) {
            appendPart(builder, event.getAddress().trim());
        }
        return builder.toString();
    }

    private static String buildTicketSubtitle(LinearLayout container, TicketResponse ticket) {
        StringBuilder builder = new StringBuilder();
        boolean booking = "BOOKING".equalsIgnoreCase(ticket.getType());
        builder.append(container.getContext().getString(
                booking ? R.string.tab_booking : R.string.tab_transport));
        if (ticket.getTicketDate() != null) {
            appendPart(builder, ticket.getTicketDate().format(DATE_FORMAT));
        }
        if (ticket.getFromTime() != null) {
            appendPart(builder, formatTime(ticket.getFromTime()));
        }
        String from = ticket.getFromAddress();
        String to = ticket.getToAddress();
        if (from != null && !from.trim().isEmpty() && to != null && !to.trim().isEmpty()) {
            appendPart(builder, from.trim() + " — " + to.trim());
        } else if (from != null && !from.trim().isEmpty()) {
            appendPart(builder, from.trim());
        } else if (to != null && !to.trim().isEmpty()) {
            appendPart(builder, to.trim());
        }
        return builder.toString();
    }

    private static String formatTime(LocalTime time) {
        return time.format(TIME_FORMAT);
    }

    private static void appendPart(StringBuilder builder, String part) {
        if (builder.length() > 0) {
            builder.append(" • ");
        }
        builder.append(part);
    }
}
