package com.byventure.app.ui.trip.model;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;

import com.byventure.app.data.mapper.TripResponseMapper;
import com.byventure.app.data.remote.ApiCallback;
import com.byventure.app.data.remote.ApiError;
import com.byventure.app.data.remote.dto.request.CreateEventRequest;
import com.byventure.app.data.remote.dto.request.CreateExpenseRequest;
import com.byventure.app.data.remote.dto.request.CreateTicketRequest;
import com.byventure.app.data.remote.dto.request.UpdateBudgetRequest;
import com.byventure.app.data.remote.dto.request.UpdateEventRequest;
import com.byventure.app.data.remote.dto.request.UpdateTicketRequest;
import com.byventure.app.data.remote.dto.response.BudgetCategoryBreakdownResponse;
import com.byventure.app.data.remote.dto.response.BudgetResponse;
import com.byventure.app.data.remote.dto.response.EventResponse;
import com.byventure.app.data.remote.dto.response.ExpenseResponse;
import com.byventure.app.data.remote.dto.response.TicketResponse;
import com.byventure.app.data.remote.dto.response.TravelResponse;
import com.byventure.app.data.repository.TripRepository;
import com.byventure.app.ui.trip.budget.BudgetCategory;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Состояние текущего путешествия (вкладка "Маршруты", MainFragment и экран деталей).
 *
 * ViewModel живёт на уровне Activity: одни и те же данные используют главный экран,
 * вкладки "Маршрут / Бюджет / События / Билеты" и попапы редактирования.
 * Источник данных - сервер: GET /travels/current, /budget, /expenses, /events, /tickets.
 */
public class TripViewModel extends AndroidViewModel {

    public static final int MAX_TRIP_DAYS = 60;
    public static final int MAX_TITLE_LENGTH = 60;
    public static final int MAX_ADDRESS_LENGTH = 120;
    public static final BigDecimal MAX_BUDGET = new BigDecimal("100000000");

    private final TripRepository tripRepository;

    // ---- поездка ----
    private final MutableLiveData<TravelResponse> travel = new MutableLiveData<>();
    private final MutableLiveData<LocalDate> startDate = new MutableLiveData<>();
    private final MutableLiveData<LocalDate> endDate = new MutableLiveData<>();
    @Nullable private Long travelId;

    // ---- бюджет и траты ----
    private final MutableLiveData<BudgetResponse> budget = new MutableLiveData<>();
    private final MutableLiveData<List<ExpenseResponse>> expenses =
            new MutableLiveData<>(Collections.<ExpenseResponse>emptyList());

    // ---- брони и билеты ----
    private final MutableLiveData<List<TripEntry>> entries =
            new MutableLiveData<>(Collections.<TripEntry>emptyList());
    private final MediatorLiveData<List<TripRow>> rows = new MediatorLiveData<>();

    // ---- события ----
    private final MutableLiveData<List<TripEvent>> events =
            new MutableLiveData<>(Collections.<TripEvent>emptyList());
    private final MediatorLiveData<List<TripRow>> eventRows = new MediatorLiveData<>();

    // ---- итоговый маршрут ----
    private final MediatorLiveData<List<SummaryRow>> summaryRows = new MediatorLiveData<>();

    // ---- загрузка ----
    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<ApiError> loadError = new MutableLiveData<>();
    private boolean loadingInProgress;

    private interface DayContent {
        void addRowsFor(LocalDate day, List<TripRow> out);
    }

    public TripViewModel(@NonNull Application application) {
        super(application);
        tripRepository = new TripRepository(application);

        rows.addSource(startDate, v -> rebuildRows());
        rows.addSource(endDate, v -> rebuildRows());
        rows.addSource(entries, v -> rebuildRows());

        eventRows.addSource(startDate, v -> rebuildEventRows());
        eventRows.addSource(endDate, v -> rebuildEventRows());
        eventRows.addSource(events, v -> rebuildEventRows());

        summaryRows.addSource(events, v -> rebuildSummary());
        summaryRows.addSource(entries, v -> rebuildSummary());
    }

    // ================= загрузка с сервера =================

    public LiveData<TravelResponse> getTravel() { return travel; }
    public LiveData<BudgetResponse> getBudget() { return budget; }
    public LiveData<List<ExpenseResponse>> getExpenses() { return expenses; }
    public LiveData<Boolean> getLoading() { return loading; }
    public LiveData<ApiError> getLoadError() { return loadError; }

    public boolean hasTravel() {
        return travelId != null && travel.getValue() != null;
    }

    /**
     * Загружает текущую поездку и все её данные (бюджет, траты, события, билеты).
     *
     * Если поездки нет, сервер отвечает 404 TRAVEL_NOT_FOUND - это не ошибка:
     * вкладка "Маршруты" просто остаётся на экране создания нового маршрута.
     *
     * Повторный вызов во время загрузки игнорируется. Если данные уже загружены,
     * запрос тоже не повторяется (для принудительного обновления - reloadCurrentTrip()).
     */
    public void loadCurrentTrip() {
        loadCurrentTrip(false);
    }

    public void reloadCurrentTrip() {
        loadCurrentTrip(true);
    }

    private void loadCurrentTrip(boolean force) {
        if (loadingInProgress) return;
        if (!force && hasTravel()) return;

        loadingInProgress = true;
        loading.setValue(true);
        loadError.setValue(null);

        tripRepository.getCurrentTravel(new ApiCallback<TravelResponse>() {
            @Override
            public void onSuccess(TravelResponse data) {
                if (data == null || data.getId() == null) {
                    loadingInProgress = false;
                    loading.setValue(false);
                    loadError.setValue(ApiError.local("Сервер не вернул данные поездки"));
                    return;
                }
                travelId = data.getId();
                applyTravel(data);
                loadTripDetails(data.getId());
            }

            @Override
            public void onError(ApiError error) {
                loadingInProgress = false;
                loading.setValue(false);
                if (isTravelNotFound(error)) {
                    // Поездки больше нет - старые события/бюджет/билеты тоже не должны оставаться.
                    clearTravelData();
                }
                loadError.setValue(error);
            }
        });
    }

    /**
     * Полный сброс состояния текущей поездки.
     * Нужен при выходе из аккаунта / 401, чтобы данные одного пользователя
     * не остались в Activity-scoped ViewModel после входа другого.
     */
    public void resetState() {
        loadingInProgress = false;
        loading.setValue(false);
        clearTravelData();
        loadError.setValue(null);
    }

    private void clearTravelData() {
        travelId = null;
        travel.setValue(null);
        startDate.setValue(null);
        endDate.setValue(null);
        budget.setValue(null);
        expenses.setValue(Collections.<ExpenseResponse>emptyList());
        events.setValue(Collections.<TripEvent>emptyList());
        entries.setValue(Collections.<TripEntry>emptyList());
    }

    private void applyTravel(TravelResponse data) {
        travel.setValue(data);
        startDate.setValue(data.getStartDate());
        endDate.setValue(data.getEndDate());
    }

    /**
     * После поездки параллельно подтягиваются её разделы.
     * Ошибка "бюджет не найден" (404 BUDGET_NOT_FOUND) допустима - бюджет мог не задаваться.
     */
    private void loadTripDetails(long id) {
        final AtomicInteger pending = new AtomicInteger(4);

        tripRepository.getBudget(id, new ApiCallback<BudgetResponse>() {
            @Override
            public void onSuccess(BudgetResponse data) {
                budget.setValue(data);
                finishDetailRequest(pending);
            }

            @Override
            public void onError(ApiError error) {
                if (isBudgetNotFound(error)) {
                    budget.setValue(null);
                } else {
                    recordLoadError(error);
                }
                finishDetailRequest(pending);
            }
        });

        tripRepository.getExpenses(id, new ApiCallback<List<ExpenseResponse>>() {
            @Override
            public void onSuccess(List<ExpenseResponse> data) {
                expenses.setValue(data == null
                        ? Collections.<ExpenseResponse>emptyList()
                        : Collections.unmodifiableList(new ArrayList<>(data)));
                finishDetailRequest(pending);
            }

            @Override
            public void onError(ApiError error) {
                recordLoadError(error);
                finishDetailRequest(pending);
            }
        });

        tripRepository.getEvents(id, new ApiCallback<List<EventResponse>>() {
            @Override
            public void onSuccess(List<EventResponse> data) {
                List<TripEvent> mapped = new ArrayList<>();
                if (data != null) {
                    for (EventResponse response : data) {
                        mapped.add(TripResponseMapper.toTripEvent(response));
                    }
                }
                Collections.sort(mapped, TripEvent.COMPARATOR);
                events.setValue(Collections.unmodifiableList(mapped));
                finishDetailRequest(pending);
            }

            @Override
            public void onError(ApiError error) {
                recordLoadError(error);
                finishDetailRequest(pending);
            }
        });

        tripRepository.getTickets(id, new ApiCallback<List<TicketResponse>>() {
            @Override
            public void onSuccess(List<TicketResponse> data) {
                List<TripEntry> mapped = new ArrayList<>();
                if (data != null) {
                    for (TicketResponse response : data) {
                        TripEntry entry = TripResponseMapper.toTripEntry(response);
                        if (entry != null) mapped.add(entry);
                    }
                }
                Collections.sort(mapped, TripEntry.COMPARATOR);
                entries.setValue(Collections.unmodifiableList(mapped));
                finishDetailRequest(pending);
            }

            @Override
            public void onError(ApiError error) {
                recordLoadError(error);
                finishDetailRequest(pending);
            }
        });
    }

    private void finishDetailRequest(AtomicInteger pending) {
        if (pending.decrementAndGet() == 0) {
            loadingInProgress = false;
            loading.setValue(false);
        }
    }

    private void recordLoadError(ApiError error) {
        if (loadError.getValue() == null) {
            loadError.setValue(error);
        }
    }

    public static boolean isTravelNotFound(@Nullable ApiError error) {
        return error != null && "TRAVEL_NOT_FOUND".equals(error.getCode());
    }

    private static boolean isBudgetNotFound(@Nullable ApiError error) {
        return error != null && "BUDGET_NOT_FOUND".equals(error.getCode());
    }

    // ================= даты =================
    public LiveData<LocalDate> getStartDate() { return startDate; }
    public LiveData<LocalDate> getEndDate() { return endDate; }
    public void setStartDate(@Nullable LocalDate d) { startDate.setValue(d); }
    public void setEndDate(@Nullable LocalDate d) { endDate.setValue(d); }

    // ================= бюджет =================

    /**
     * Обновляет только сумму бюджета, не меняя набор категорий
     * (categoryIds == null в PUT /budget означает "оставить текущие").
     *
     * Если бюджета ещё нет (поездка создана без него), сервер требует хотя бы одну
     * категорию - в этом случае подставляем все категории из справочника.
     */
    public void updateBudget(BigDecimal totalAmount, ApiCallback<BudgetResponse> callback) {
        final Long id = travelId;
        if (id == null) {
            callback.onError(ApiError.local("Поездка ещё не загружена"));
            return;
        }

        if (budget.getValue() != null) {
            sendBudgetUpdate(id, totalAmount, null, callback);
            return;
        }

        tripRepository.loadCategoryIds(new ApiCallback<Map<String, Integer>>() {
            @Override
            public void onSuccess(Map<String, Integer> categoryIds) {
                List<Integer> allIds = new ArrayList<>(categoryIds.values());
                sendBudgetUpdate(id, totalAmount, allIds, callback);
            }

            @Override
            public void onError(ApiError error) {
                callback.onError(error);
            }
        });
    }

    private void sendBudgetUpdate(long id,
                                  BigDecimal totalAmount,
                                  @Nullable List<Integer> categoryIds,
                                  ApiCallback<BudgetResponse> callback) {
        tripRepository.updateBudget(id, new UpdateBudgetRequest(totalAmount, null, categoryIds),
                new ApiCallback<BudgetResponse>() {
                    @Override
                    public void onSuccess(BudgetResponse data) {
                        budget.setValue(data);
                        callback.onSuccess(data);
                    }

                    @Override
                    public void onError(ApiError error) {
                        callback.onError(error);
                    }
                });
    }

    public void addExpense(int categoryId,
                           String title,
                           BigDecimal amount,
                           LocalDate expenseDate,
                           ApiCallback<ExpenseResponse> callback) {
        final Long id = travelId;
        if (id == null) {
            callback.onError(ApiError.local("Поездка ещё не загружена"));
            return;
        }

        tripRepository.createExpense(id,
                new CreateExpenseRequest(categoryId, title, amount, expenseDate),
                new ApiCallback<ExpenseResponse>() {
                    @Override
                    public void onSuccess(ExpenseResponse data) {
                        // Сервер пересчитывает spent/remaining сам - забираем свежий бюджет и траты.
                        reloadBudgetAndExpenses(id);
                        callback.onSuccess(data);
                    }

                    @Override
                    public void onError(ApiError error) {
                        callback.onError(error);
                    }
                });
    }

    /**
     * Удаляет трату (DELETE /travels/{travelId}/expenses/{expenseId}) и обновляет
     * список трат и бюджет. Сначала убираем строку локально, чтобы список
     * отреагировал сразу, затем забираем с сервера пересчитанный бюджет.
     */
    public void removeExpense(@Nullable Long expenseId, ApiCallback<Void> callback) {
        final Long id = travelId;
        if (id == null || expenseId == null) {
            callback.onError(ApiError.local("Трата ещё не загружена"));
            return;
        }

        tripRepository.deleteExpense(id, expenseId, new ApiCallback<Void>() {
            @Override
            public void onSuccess(Void data) {
                List<ExpenseResponse> current = expenses.getValue();
                List<ExpenseResponse> updated = new ArrayList<>(
                        current == null ? Collections.<ExpenseResponse>emptyList() : current);
                for (int i = updated.size() - 1; i >= 0; i--) {
                    if (expenseId.equals(updated.get(i).getId())) updated.remove(i);
                }
                expenses.setValue(Collections.unmodifiableList(updated));
                reloadBudgetAndExpenses(id);
                callback.onSuccess(null);
            }

            @Override
            public void onError(ApiError error) {
                callback.onError(error);
            }
        });
    }

    private void reloadBudgetAndExpenses(long id) {
        tripRepository.getBudget(id, new ApiCallback<BudgetResponse>() {
            @Override
            public void onSuccess(BudgetResponse data) {
                budget.setValue(data);
            }

            @Override
            public void onError(ApiError error) {
                if (isBudgetNotFound(error)) budget.setValue(null);
                recordLoadError(error);
            }
        });

        tripRepository.getExpenses(id, new ApiCallback<List<ExpenseResponse>>() {
            @Override
            public void onSuccess(List<ExpenseResponse> data) {
                expenses.setValue(data == null
                        ? Collections.<ExpenseResponse>emptyList()
                        : Collections.unmodifiableList(new ArrayList<>(data)));
            }

            @Override
            public void onError(ApiError error) {
                recordLoadError(error);
            }
        });
    }

    // ================= брони и билеты =================
    public LiveData<List<TripEntry>> getEntries() { return entries; }
    public LiveData<List<TripRow>> getRows() { return rows; }

    @Nullable
    public TripEntry findEntry(String id) {
        List<TripEntry> list = entries.getValue();
        if (list == null) return null;
        for (TripEntry e : list) {
            if (e.getId().equals(id)) return e;
        }
        return null;
    }

    /** Категории, выбранные в бюджете поездки (в порядке ответа сервера). */
    public List<BudgetCategory> getSelectedCategoryList() {
        List<BudgetCategory> result = new ArrayList<>();
        BudgetResponse b = budget.getValue();
        if (b == null || b.getCategories() == null) return result;
        for (BudgetCategoryBreakdownResponse item : b.getCategories()) {
            BudgetCategory category = BudgetCategory.fromCode(item.getCode());
            if (category != null && !result.contains(category)) result.add(category);
        }
        return result;
    }

    public void addEntry(TripEntry entry, ApiCallback<TripEntry> callback) {
        final Long id = travelId;
        if (id == null) {
            callback.onError(ApiError.local("Поездка ещё не загружена"));
            return;
        }
        final Integer categoryId = categoryIdFor(entry.getCategory());
        if (categoryId == null) {
            callback.onError(ApiError.local("Категория не найдена в бюджете поездки"));
            return;
        }

        CreateTicketRequest request = new CreateTicketRequest(
                entry.getType().name(),
                categoryId,
                entry.getTitle(),
                entry.getDate(),
                entry.getFromAddress(),
                entry.getFromTime(),
                entry.isTransport() ? entry.getToAddress() : null,
                entry.isTransport() ? entry.getToTime() : null
        );
        tripRepository.createTicket(id, request, new ApiCallback<TicketResponse>() {
            @Override
            public void onSuccess(TicketResponse data) {
                TripEntry mapped = TripResponseMapper.toTripEntry(data);
                if (mapped == null) {
                    callback.onError(ApiError.local("Сервер вернул неизвестную категорию билета"));
                    return;
                }
                List<TripEntry> list = new ArrayList<>(entries.getValue());
                list.add(mapped);
                Collections.sort(list, TripEntry.COMPARATOR);
                entries.setValue(Collections.unmodifiableList(list));
                callback.onSuccess(mapped);
            }

            @Override
            public void onError(ApiError error) {
                callback.onError(error);
            }
        });
    }

    public void updateEntry(TripEntry updated, ApiCallback<TripEntry> callback) {
        final Long id = travelId;
        if (id == null) {
            callback.onError(ApiError.local("Поездка ещё не загружена"));
            return;
        }
        final Long ticketId = parseId(updated.getId());
        if (ticketId == null) {
            callback.onError(ApiError.local("Некорректный идентификатор билета"));
            return;
        }
        final Integer categoryId = categoryIdFor(updated.getCategory());
        if (categoryId == null) {
            callback.onError(ApiError.local("Категория не найдена в бюджете поездки"));
            return;
        }

        UpdateTicketRequest request = new UpdateTicketRequest(
                updated.getType().name(),
                categoryId,
                updated.getTitle(),
                updated.getDate(),
                updated.getFromAddress(),
                updated.getFromTime(),
                updated.isTransport() ? updated.getToAddress() : null,
                updated.isTransport() ? updated.getToTime() : null
        );
        tripRepository.updateTicket(id, ticketId, request, new ApiCallback<TicketResponse>() {
            @Override
            public void onSuccess(TicketResponse data) {
                TripEntry mapped = TripResponseMapper.toTripEntry(data);
                if (mapped == null) {
                    callback.onError(ApiError.local("Сервер вернул неизвестную категорию билета"));
                    return;
                }
                List<TripEntry> list = new ArrayList<>(entries.getValue());
                for (int i = 0; i < list.size(); i++) {
                    if (list.get(i).getId().equals(updated.getId())) {
                        list.set(i, mapped);
                        break;
                    }
                }
                Collections.sort(list, TripEntry.COMPARATOR);
                entries.setValue(Collections.unmodifiableList(list));
                callback.onSuccess(mapped);
            }

            @Override
            public void onError(ApiError error) {
                callback.onError(error);
            }
        });
    }

    public void removeEntry(String entryId, ApiCallback<Void> callback) {
        final Long id = travelId;
        if (id == null) {
            callback.onError(ApiError.local("Поездка ещё не загружена"));
            return;
        }
        final Long ticketId = parseId(entryId);
        if (ticketId == null) {
            callback.onError(ApiError.local("Некорректный идентификатор билета"));
            return;
        }
        tripRepository.deleteTicket(id, ticketId, new ApiCallback<Void>() {
            @Override
            public void onSuccess(Void data) {
                List<TripEntry> list = new ArrayList<>(entries.getValue());
                for (int i = list.size() - 1; i >= 0; i--) {
                    if (list.get(i).getId().equals(entryId)) list.remove(i);
                }
                entries.setValue(Collections.unmodifiableList(list));
                callback.onSuccess(null);
            }

            @Override
            public void onError(ApiError error) {
                callback.onError(error);
            }
        });
    }

    @Nullable
    private Integer categoryIdFor(BudgetCategory category) {
        BudgetResponse b = budget.getValue();
        if (b == null || b.getCategories() == null) return null;
        for (BudgetCategoryBreakdownResponse item : b.getCategories()) {
            if (category.name().equalsIgnoreCase(item.getCode())) return item.getId();
        }
        return null;
    }

    // ================= события =================
    public LiveData<List<TripEvent>> getEvents() { return events; }
    public LiveData<List<TripRow>> getEventRows() { return eventRows; }

    @Nullable
    public TripEvent findEvent(String id) {
        List<TripEvent> list = events.getValue();
        if (list == null) return null;
        for (TripEvent e : list) {
            if (e.getId().equals(id)) return e;
        }
        return null;
    }

    public void addEvent(TripEvent event, ApiCallback<TripEvent> callback) {
        final Long id = travelId;
        if (id == null) {
            callback.onError(ApiError.local("Поездка ещё не загружена"));
            return;
        }
        CreateEventRequest request = new CreateEventRequest(
                event.getTitle(),
                event.getAddress(),
                event.getDate(),
                event.getTime()
        );
        tripRepository.createEvent(id, request, new ApiCallback<EventResponse>() {
            @Override
            public void onSuccess(EventResponse data) {
                TripEvent mapped = TripResponseMapper.toTripEvent(data);
                List<TripEvent> list = new ArrayList<>(events.getValue());
                list.add(mapped);
                Collections.sort(list, TripEvent.COMPARATOR);
                events.setValue(Collections.unmodifiableList(list));
                callback.onSuccess(mapped);
            }

            @Override
            public void onError(ApiError error) {
                callback.onError(error);
            }
        });
    }

    public void updateEvent(TripEvent updated, ApiCallback<TripEvent> callback) {
        final Long id = travelId;
        if (id == null) {
            callback.onError(ApiError.local("Поездка ещё не загружена"));
            return;
        }
        final Long eventId = parseId(updated.getId());
        if (eventId == null) {
            callback.onError(ApiError.local("Некорректный идентификатор события"));
            return;
        }
        UpdateEventRequest request = new UpdateEventRequest(
                updated.getTitle(),
                updated.getAddress(),
                updated.getDate(),
                updated.getTime()
        );
        tripRepository.updateEvent(id, eventId, request, new ApiCallback<EventResponse>() {
            @Override
            public void onSuccess(EventResponse data) {
                TripEvent mapped = TripResponseMapper.toTripEvent(data);
                List<TripEvent> list = new ArrayList<>(events.getValue());
                for (int i = 0; i < list.size(); i++) {
                    if (list.get(i).getId().equals(updated.getId())) {
                        list.set(i, mapped);
                        break;
                    }
                }
                Collections.sort(list, TripEvent.COMPARATOR);
                events.setValue(Collections.unmodifiableList(list));
                callback.onSuccess(mapped);
            }

            @Override
            public void onError(ApiError error) {
                callback.onError(error);
            }
        });
    }

    public void removeEvent(String eventId, ApiCallback<Void> callback) {
        final Long id = travelId;
        if (id == null) {
            callback.onError(ApiError.local("Поездка ещё не загружена"));
            return;
        }
        final Long serverId = parseId(eventId);
        if (serverId == null) {
            callback.onError(ApiError.local("Некорректный идентификатор события"));
            return;
        }
        tripRepository.deleteEvent(id, serverId, new ApiCallback<Void>() {
            @Override
            public void onSuccess(Void data) {
                List<TripEvent> list = new ArrayList<>(events.getValue());
                for (int i = list.size() - 1; i >= 0; i--) {
                    if (list.get(i).getId().equals(eventId)) list.remove(i);
                }
                events.setValue(Collections.unmodifiableList(list));
                callback.onSuccess(null);
            }

            @Override
            public void onError(ApiError error) {
                callback.onError(error);
            }
        });
    }

    @Nullable
    private Long parseId(String id) {
        try {
            return Long.parseLong(id);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    // ================= итоговый маршрут =================
    public LiveData<List<SummaryRow>> getSummaryRows() { return summaryRows; }

    // ================= построение списков =================

    private void rebuildRows() {
        rows.setValue(buildDays((day, out) -> {
            for (TripEntry e : entries.getValue()) {
                if (e.getDate().equals(day)) out.add(new TripRow.Entry(e));
            }
        }));
    }

    private void rebuildEventRows() {
        eventRows.setValue(buildDays((day, out) -> {
            for (TripEvent e : events.getValue()) {
                if (e.getDate().equals(day)) out.add(new TripRow.EventItem(e));
            }
        }));
    }

    /** Для каждого дня поездки: заголовок, содержимое дня, кнопка "Добавить". */
    private List<TripRow> buildDays(DayContent content) {
        List<TripRow> result = new ArrayList<>();
        LocalDate s = startDate.getValue();
        LocalDate e = endDate.getValue();
        if (s == null || e == null || ChronoUnit.DAYS.between(s, e) >= MAX_TRIP_DAYS) return result;

        for (LocalDate d = s; !d.isAfter(e); d = d.plusDays(1)) {
            result.add(new TripRow.DateHeader(d));
            content.addRowsFor(d, result);
            result.add(new TripRow.AddButton(d));
        }
        return result;
    }

    /**
     * Итоговый маршрут: события и билеты/брони в одном таймлайне по дням.
     * Транспортный билет даёт две точки - отправление и прибытие.
     * бронь - одну точку (место бронирования).
     */
    private void rebuildSummary() {
        List<SummaryPoint> points = new ArrayList<>();

        List<TripEvent> eventList = events.getValue();
        if (eventList != null) {
            for (TripEvent e : eventList) {
                points.add(new SummaryPoint(
                        "event:" + e.getId(),
                        e.getDate(),
                        e.getTime(),
                        e.getAddress(),
                        0
                ));
            }
        }

        List<TripEntry> entryList = entries.getValue();
        if (entryList != null) {
            for (TripEntry e : entryList) {
                points.add(new SummaryPoint(
                        "entry:" + e.getId() + ":from",
                        e.getDate(),
                        e.getFromTime(),
                        e.getFromAddress(),
                        1
                ));
                if (e.isTransport() && e.getToTime() != null && e.getToAddress() != null) {
                    points.add(new SummaryPoint(
                            "entry:" + e.getId() + ":to",
                            e.getDate(),
                            e.getToTime(),
                            e.getToAddress(),
                            1
                    ));
                }
            }
        }

        Collections.sort(points, SUMMARY_POINT_COMPARATOR);

        List<SummaryRow> result = new ArrayList<>();
        int i = 0;
        while (i < points.size()) {
            LocalDate day = points.get(i).date;
            int j = i;
            while (j < points.size() && points.get(j).date.equals(day)) j++;

            result.add(new SummaryRow.DateHeader(day));
            for (int k = i; k < j; k++) {
                SummaryPoint p = points.get(k);
                result.add(new SummaryRow.Point(
                        p.id,
                        p.time,
                        p.address,
                        k == i,
                        k == j - 1
                ));
            }
            i = j;
        }
        summaryRows.setValue(result);
    }

    private static final Comparator<SummaryPoint> SUMMARY_POINT_COMPARATOR =
            Comparator.comparing((SummaryPoint p) -> p.date)
                    .thenComparing(p -> p.time)
                    .thenComparing(p -> p.kind)
                    .thenComparing(p -> p.id);

    private static final class SummaryPoint {
        final String id;
        final LocalDate date;
        final LocalTime time;
        final String address;
        final int kind;

        SummaryPoint(String id, LocalDate date, LocalTime time, String address, int kind) {
            this.id = id;
            this.date = date;
            this.time = time;
            this.address = address;
            this.kind = kind;
        }
    }
}
