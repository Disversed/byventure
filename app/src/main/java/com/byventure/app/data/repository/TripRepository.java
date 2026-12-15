package com.byventure.app.data.repository;

import android.content.Context;

import com.byventure.app.data.remote.ApiCallback;
import com.byventure.app.data.remote.ApiCalls;
import com.byventure.app.data.remote.ApiClient;
import com.byventure.app.data.remote.ApiError;
import com.byventure.app.data.remote.api.ByVentureApi;
import com.byventure.app.data.remote.dto.request.CreateTravelPlanRequest;
import com.byventure.app.data.remote.dto.response.BudgetCategoryResponse;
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
}
