package com.byventure.app.ui.trip.details;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;

import com.byventure.app.R;
import com.byventure.app.data.remote.ApiCallback;
import com.byventure.app.data.remote.ApiError;
import com.byventure.app.data.remote.dto.response.EventResponse;
import com.byventure.app.data.remote.dto.response.TicketResponse;
import com.byventure.app.data.remote.dto.response.TravelResponse;
import com.byventure.app.data.repository.TripRepository;
import com.byventure.app.ui.trip.details.TripDetailModels.EventRow;
import com.byventure.app.ui.trip.details.TripDetailModels.RouteRow;
import com.byventure.app.ui.trip.details.TripDetailModels.TicketRow;

import java.util.Collections;
import java.util.List;

/**
 * ViewModel экрана подробностей поездки (архивный режим).
 * Живёт на уровне TripDetailFragment и переиспользуется всеми четырьмя вкладками.
 * Каждая поездка загружается один раз тремя существующими GET-запросами.
 */
public class TripDetailViewModel extends AndroidViewModel {

    private final TripRepository repository;

    private final MutableLiveData<SectionState<TravelResponse>> travelState =
            new MutableLiveData<>(SectionState.loading());
    private final MutableLiveData<SectionState<List<EventResponse>>> eventsState =
            new MutableLiveData<>(SectionState.loading());
    private final MutableLiveData<SectionState<List<TicketResponse>>> ticketsState =
            new MutableLiveData<>(SectionState.loading());

    private final MediatorLiveData<SectionState<List<EventRow>>> eventRowsState =
            new MediatorLiveData<>();
    private final MediatorLiveData<SectionState<List<TicketRow>>> ticketRowsState =
            new MediatorLiveData<>();
    private final MediatorLiveData<SectionState<List<RouteRow>>> routeRowsState =
            new MediatorLiveData<>();

    private long loadedTravelId = Long.MIN_VALUE;
    private int requestGeneration = 0;

    public TripDetailViewModel(@NonNull Application application) {
        super(application);
        repository = new TripRepository(application);

        eventRowsState.addSource(eventsState, this::mapEventRows);
        ticketRowsState.addSource(ticketsState, this::mapTicketRows);
        routeRowsState.addSource(eventsState, state -> rebuildRouteRows());
        routeRowsState.addSource(ticketsState, state -> rebuildRouteRows());
    }

    public LiveData<SectionState<TravelResponse>> getTravelState() {
        return travelState;
    }

    public LiveData<SectionState<List<EventRow>>> getEventRowsState() {
        return eventRowsState;
    }

    public LiveData<SectionState<List<TicketRow>>> getTicketRowsState() {
        return ticketRowsState;
    }

    public LiveData<SectionState<List<RouteRow>>> getRouteRowsState() {
        return routeRowsState;
    }

    /** Повторная загрузка после ошибки (например, по кнопке «Повторить»). */
    public void retry(long travelId) {
        loadedTravelId = Long.MIN_VALUE;
        load(travelId);
    }

    /** Загружает данные выбранной поездки. Повторный вызов с тем же id сеть не трогает. */
    public void load(long travelId) {
        if (loadedTravelId == travelId) {
            return;
        }
        loadedTravelId = travelId;
        final int generation = ++requestGeneration;

        travelState.setValue(SectionState.loading());
        eventsState.setValue(SectionState.loading());
        ticketsState.setValue(SectionState.loading());

        if (travelId <= 0) {
            ApiError error = ApiError.local(
                    getApplication().getString(R.string.trip_detail_error));
            travelState.setValue(SectionState.error(error));
            eventsState.setValue(SectionState.error(error));
            ticketsState.setValue(SectionState.error(error));
            return;
        }

        repository.getTravel(travelId, new ApiCallback<TravelResponse>() {
            @Override
            public void onSuccess(TravelResponse data) {
                if (generation != requestGeneration) return;
                travelState.setValue(SectionState.success(data));
            }

            @Override
            public void onError(ApiError error) {
                if (generation != requestGeneration) return;
                travelState.setValue(SectionState.error(error));
            }
        });

        repository.getTravelEvents(travelId, new ApiCallback<List<EventResponse>>() {
            @Override
            public void onSuccess(List<EventResponse> data) {
                if (generation != requestGeneration) return;
                eventsState.setValue(SectionState.success(
                        data == null ? Collections.<EventResponse>emptyList() : data));
            }

            @Override
            public void onError(ApiError error) {
                if (generation != requestGeneration) return;
                eventsState.setValue(SectionState.error(error));
            }
        });

        repository.getTravelTickets(travelId, new ApiCallback<List<TicketResponse>>() {
            @Override
            public void onSuccess(List<TicketResponse> data) {
                if (generation != requestGeneration) return;
                ticketsState.setValue(SectionState.success(
                        data == null ? Collections.<TicketResponse>emptyList() : data));
            }

            @Override
            public void onError(ApiError error) {
                if (generation != requestGeneration) return;
                ticketsState.setValue(SectionState.error(error));
            }
        });
    }

    // ================= маппинг =================

    private String fallbackTitle() {
        return getApplication().getString(R.string.trip_detail_untitled);
    }

    private void mapEventRows(SectionState<List<EventResponse>> state) {
        switch (state.status) {
            case LOADING:
                eventRowsState.setValue(SectionState.loading());
                break;
            case ERROR:
                eventRowsState.setValue(SectionState.error(state.error));
                break;
            case SUCCESS:
                eventRowsState.setValue(SectionState.success(
                        TripDetailMapper.buildEventRows(state.data, fallbackTitle())));
                break;
        }
    }

    private void mapTicketRows(SectionState<List<TicketResponse>> state) {
        switch (state.status) {
            case LOADING:
                ticketRowsState.setValue(SectionState.loading());
                break;
            case ERROR:
                ticketRowsState.setValue(SectionState.error(state.error));
                break;
            case SUCCESS:
                ticketRowsState.setValue(SectionState.success(
                        TripDetailMapper.buildTicketRows(state.data, fallbackTitle())));
                break;
        }
    }

    private void rebuildRouteRows() {
        SectionState<List<EventResponse>> events = eventsState.getValue();
        SectionState<List<TicketResponse>> tickets = ticketsState.getValue();
        if (events == null || tickets == null) {
            routeRowsState.setValue(SectionState.loading());
            return;
        }
        if (events.status == SectionState.Status.ERROR) {
            routeRowsState.setValue(SectionState.error(events.error));
            return;
        }
        if (tickets.status == SectionState.Status.ERROR) {
            routeRowsState.setValue(SectionState.error(tickets.error));
            return;
        }
        if (events.status == SectionState.Status.LOADING
                || tickets.status == SectionState.Status.LOADING) {
            routeRowsState.setValue(SectionState.loading());
            return;
        }
        routeRowsState.setValue(SectionState.success(
                TripDetailMapper.buildRouteRows(events.data, tickets.data, fallbackTitle())));
    }

}
