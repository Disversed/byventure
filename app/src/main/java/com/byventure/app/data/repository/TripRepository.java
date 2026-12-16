package com.byventure.app.data.repository;

import android.content.Context;

import com.byventure.app.data.remote.ApiCallback;
import com.byventure.app.data.remote.ApiCalls;
import com.byventure.app.data.remote.ApiClient;
import com.byventure.app.data.remote.ApiError;
import com.byventure.app.data.remote.api.ByVentureApi;
import com.byventure.app.data.remote.dto.request.CreateEventRequest;
import com.byventure.app.data.remote.dto.request.CreateExpenseRequest;
import com.byventure.app.data.remote.dto.request.CreateTicketRequest;
import com.byventure.app.data.remote.dto.request.CreateTravelPlanRequest;
import com.byventure.app.data.remote.dto.request.UpdateBudgetRequest;
import com.byventure.app.data.remote.dto.request.UpdateEventRequest;
import com.byventure.app.data.remote.dto.request.UpdateExpenseRequest;
import com.byventure.app.data.remote.dto.request.UpdateTicketRequest;
import com.byventure.app.data.remote.dto.request.UpdateTravelRequest;
import com.byventure.app.data.remote.dto.response.BudgetCategoryResponse;
import com.byventure.app.data.remote.dto.response.BudgetResponse;
import com.byventure.app.data.remote.dto.response.EventResponse;
import com.byventure.app.data.remote.dto.response.ExpenseResponse;
import com.byventure.app.data.remote.dto.response.TicketResponse;
import com.byventure.app.data.remote.dto.response.TravelListItemResponse;
import com.byventure.app.data.remote.dto.response.TravelResponse;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Работа с поездками.
 *
 * Токен добавляется автоматически в ApiClient. Если сервер ответил 401,
 * сессия очищается, а MainActivity показывает экран входа.
 */
public final class TripRepository {

    private final ByVentureApi api;

    public TripRepository(Context context) {
        api = ApiClient.get(context).api();
    }

    /**
     * Загружает справочник категорий и возвращает отображение
     * code -> id (HOUSING -> 1, FOOD -> 2, ...).
     * Эти id нужны в теле создания поездки и билетов.
     */
    public void loadCategoryIds(final ApiCallback<Map<String, Integer>> callback) {
        ApiCalls.enqueue(api.getBudgetCategories(),
                new ApiCallback<List<BudgetCategoryResponse>>() {
                    @Override
                    public void onSuccess(List<BudgetCategoryResponse> data) {
                        Map<String, Integer> result = new HashMap<>();
                        if (data != null) {
                            for (BudgetCategoryResponse category : data) {
                                if (category.getCode() != null && category.getId() != null) {
                                    result.put(category.getCode(), category.getId());
                                }
                            }
                        }
                        if (result.isEmpty()) {
                            callback.onError(ApiError.local("Сервер не вернул категории бюджета"));
                        } else {
                            callback.onSuccess(result);
                        }
                    }

                    @Override
                    public void onError(ApiError error) {
                        callback.onError(error);
                    }
                });
    }

    public void createTravelPlan(CreateTravelPlanRequest request,
                                 ApiCallback<TravelResponse> callback) {
        ApiCalls.enqueue(api.createTravelPlan(request), callback);
    }

    /**
     * Текущая поездка пользователя.
     * 404 / TRAVEL_NOT_FOUND значит, что активной поездки нет —
     * в этом случае вкладка «Маршруты» должна показывать создание маршрута.
     */
    public void getCurrentTravel(ApiCallback<TravelResponse> callback) {
        ApiCalls.enqueue(api.getCurrentTravel(), callback);
    }

    public void getTravels(ApiCallback<List<TravelListItemResponse>> callback) {
        ApiCalls.enqueue(api.getTravels(), callback);
    }

    public void getTravel(long travelId, ApiCallback<TravelResponse> callback) {
        ApiCalls.enqueue(api.getTravel(travelId), callback);
    }

    public void updateTravel(long travelId,
                             UpdateTravelRequest request,
                             ApiCallback<TravelResponse> callback) {
        ApiCalls.enqueue(api.updateTravel(travelId, request), callback);
    }

    public void deleteTravel(long travelId, ApiCallback<Void> callback) {
        ApiCalls.enqueueVoid(api.deleteTravel(travelId), callback);
    }

    // ---------- Бюджет и траты ----------

    public void getBudget(long travelId, ApiCallback<BudgetResponse> callback) {
        ApiCalls.enqueue(api.getBudget(travelId), callback);
    }

    public void updateBudget(long travelId,
                             UpdateBudgetRequest request,
                             ApiCallback<BudgetResponse> callback) {
        ApiCalls.enqueue(api.updateBudget(travelId, request), callback);
    }

    public void getExpenses(long travelId, ApiCallback<List<ExpenseResponse>> callback) {
        ApiCalls.enqueue(api.getExpenses(travelId), callback);
    }

    public void createExpense(long travelId,
                              CreateExpenseRequest request,
                              ApiCallback<ExpenseResponse> callback) {
        ApiCalls.enqueue(api.createExpense(travelId, request), callback);
    }

    public void updateExpense(long travelId,
                              long expenseId,
                              UpdateExpenseRequest request,
                              ApiCallback<ExpenseResponse> callback) {
        ApiCalls.enqueue(api.updateExpense(travelId, expenseId, request), callback);
    }

    public void deleteExpense(long travelId, long expenseId, ApiCallback<Void> callback) {
        ApiCalls.enqueueVoid(api.deleteExpense(travelId, expenseId), callback);
    }

    // ---------- События ----------

    public void getEvents(long travelId, ApiCallback<List<EventResponse>> callback) {
        ApiCalls.enqueue(api.getEvents(travelId), callback);
    }

    public void createEvent(long travelId,
                            CreateEventRequest request,
                            ApiCallback<EventResponse> callback) {
        ApiCalls.enqueue(api.createEvent(travelId, request), callback);
    }

    public void updateEvent(long travelId,
                            long eventId,
                            UpdateEventRequest request,
                            ApiCallback<EventResponse> callback) {
        ApiCalls.enqueue(api.updateEvent(travelId, eventId, request), callback);
    }

    public void deleteEvent(long travelId, long eventId, ApiCallback<Void> callback) {
        ApiCalls.enqueueVoid(api.deleteEvent(travelId, eventId), callback);
    }

    // ---------- Билеты и брони ----------

    public void getTickets(long travelId, ApiCallback<List<TicketResponse>> callback) {
        ApiCalls.enqueue(api.getTickets(travelId), callback);
    }

    public void createTicket(long travelId,
                             CreateTicketRequest request,
                             ApiCallback<TicketResponse> callback) {
        ApiCalls.enqueue(api.createTicket(travelId, request), callback);
    }

    public void updateTicket(long travelId,
                             long ticketId,
                             UpdateTicketRequest request,
                             ApiCallback<TicketResponse> callback) {
        ApiCalls.enqueue(api.updateTicket(travelId, ticketId, request), callback);
    }

    public void deleteTicket(long travelId, long ticketId, ApiCallback<Void> callback) {
        ApiCalls.enqueueVoid(api.deleteTicket(travelId, ticketId), callback);
    }
}
