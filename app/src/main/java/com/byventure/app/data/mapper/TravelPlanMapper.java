package com.byventure.app.data.mapper;

import com.byventure.app.data.remote.dto.request.CreateTravelPlanRequest;
import com.byventure.app.ui.trip.budget.BudgetCategory;
import com.byventure.app.ui.trip.model.TripEntry;
import com.byventure.app.ui.trip.model.TripEvent;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Преобразует данные флоу создания маршрута (NewTripViewModel и модели UI)
 * в тело запроса POST /api/v1/travels/with-plan.
 */
public final class TravelPlanMapper {

    public static final String DEFAULT_CURRENCY = "BYN";

    private TravelPlanMapper() {
    }

    public static CreateTravelPlanRequest toRequest(
            String title,
            LocalDate startDate,
            LocalDate endDate,
            BigDecimal totalAmount,
            Set<BudgetCategory> selectedCategories,
            List<TripEntry> entries,
            List<TripEvent> events,
            Map<String, Integer> categoryIdsByCode
    ) {
        List<Integer> categoryIds = new ArrayList<>();
        for (BudgetCategory category : selectedCategories) {
            Integer id = categoryIdsByCode.get(category.name());
            if (id == null) {
                throw new IllegalStateException("Сервер не вернул категорию " + category.name());
            }
            if (!categoryIds.contains(id)) {
                categoryIds.add(id);
            }
        }
        if (categoryIds.isEmpty()) {
            throw new IllegalStateException("Не выбрано ни одной категории бюджета");
        }

        CreateTravelPlanRequest.Budget budget =
                new CreateTravelPlanRequest.Budget(totalAmount, DEFAULT_CURRENCY, categoryIds);

        List<CreateTravelPlanRequest.Event> eventDtos = new ArrayList<>();
        if (events != null) {
            for (TripEvent event : events) {
                eventDtos.add(new CreateTravelPlanRequest.Event(
                        event.getTitle(),
                        event.getAddress(),
                        event.getDate(),
                        event.getTime()
                ));
            }
        }

        List<CreateTravelPlanRequest.Ticket> ticketDtos = new ArrayList<>();
        if (entries != null) {
            for (TripEntry entry : entries) {
                Integer categoryId = categoryIdsByCode.get(entry.getCategory().name());
                if (categoryId == null) {
                    throw new IllegalStateException(
                            "Сервер не вернул категорию " + entry.getCategory().name());
                }

                boolean transport = entry.isTransport();
                ticketDtos.add(new CreateTravelPlanRequest.Ticket(
                        entry.getType().name(),
                        categoryId,
                        entry.getTitle(),
                        entry.getDate(),
                        entry.getFromAddress(),
                        entry.getFromTime(),
                        transport ? entry.getToAddress() : null,
                        transport ? entry.getToTime() : null
                ));
            }
        }

        return new CreateTravelPlanRequest(
                title,
                startDate,
                endDate,
                budget,
                Collections.unmodifiableList(eventDtos),
                Collections.unmodifiableList(ticketDtos)
        );
    }
}
