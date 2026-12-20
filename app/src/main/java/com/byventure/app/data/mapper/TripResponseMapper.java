package com.byventure.app.data.mapper;

import androidx.annotation.Nullable;

import com.byventure.app.data.remote.dto.response.EventResponse;
import com.byventure.app.data.remote.dto.response.TicketResponse;
import com.byventure.app.ui.trip.budget.BudgetCategory;
import com.byventure.app.ui.trip.model.TripEntry;
import com.byventure.app.ui.trip.model.TripEvent;

/**
 * Преобразует ответы сервера в UI-модели текущего путешествия.
 * Идентификаторы на сервере числовые, а UI-модели хранят id строкой - приводим к String.
 */
public final class TripResponseMapper {

    private TripResponseMapper() {
    }

    public static TripEvent toTripEvent(EventResponse response) {
        return TripEvent.create(
                String.valueOf(response.getId()),
                response.getEventDate(),
                response.getTitle(),
                response.getAddress(),
                response.getEventTime()
        );
    }

    /**
     * @return null, если сервер вернул неизвестный код категории - такую запись
     * нельзя корректно показать в UI и отредактировать.
     */
    @Nullable
    public static TripEntry toTripEntry(TicketResponse response) {
        BudgetCategory category = BudgetCategory.fromCode(response.getCategoryCode());
        if (category == null) return null;

        String id = String.valueOf(response.getId());
        if ("TRANSPORT_TICKET".equalsIgnoreCase(response.getType())) {
            return TripEntry.transportTicket(
                    id,
                    response.getTicketDate(),
                    response.getTitle(),
                    category,
                    response.getFromAddress(),
                    response.getFromTime(),
                    response.getToAddress(),
                    response.getToTime()
            );
        }
        return TripEntry.booking(
                id,
                response.getTicketDate(),
                response.getTitle(),
                category,
                response.getFromAddress(),
                response.getFromTime()
        );
    }
}
