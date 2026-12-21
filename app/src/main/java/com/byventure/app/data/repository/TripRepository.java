package com.byventure.app.data.repository;

import android.content.Context;

import com.byventure.app.data.remote.ApiCallback;
import com.byventure.app.data.remote.ApiCalls;
import com.byventure.app.data.remote.ApiClient;
import com.byventure.app.data.remote.ApiError;
import com.byventure.app.data.remote.api.ByVentureApi;
import com.byventure.app.data.remote.dto.request.CreateTravelPlanRequest;
import com.byventure.app.data.remote.dto.response.BudgetCategoryResponse;
import com.byventure.app.data.remote.dto.response.EventResponse;
import com.byventure.app.data.remote.dto.response.TicketResponse;
import com.byventure.app.data.remote.dto.response.TravelListItemResponse;
import com.byventure.app.data.remote.dto.response.TravelResponse;
import com.byventure.app.data.remote.dto.request.CreateArchivedRequest;
import com.byventure.app.data.remote.dto.response.ArchivedResponse;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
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

    /** Поездка по id (с бюджетом и категориями). */
    public void getTravel(long travelId, ApiCallback<TravelResponse> callback) {
        ApiCalls.enqueue(api.getTravel(travelId), callback);
    }

    /** События поездки. */
    public void getTravelEvents(long travelId, ApiCallback<List<EventResponse>> callback) {
        ApiCalls.enqueue(api.getTravelEvents(travelId), callback);
    }

    /** Билеты и брони поездки. */
    public void getTravelTickets(long travelId, ApiCallback<List<TicketResponse>> callback) {
        ApiCalls.enqueue(api.getTravelTickets(travelId), callback);
    }


    private static final boolean TEST_ARCHIVE_ALL_TRAVELS = true;
    public void loadArchivedTravels(Long userId,
                                    ApiCallback<List<TravelListItemResponse>> callback){
        if(userId == null){
            callback.onError(ApiError.local("Не удалось определить пользователя"));
            return;
        }

        ApiCalls.enqueue(
                api.getTravels(),
                new ApiCallback<List<TravelListItemResponse>>() {
                    @Override
                    public void onSuccess(List<TravelListItemResponse> travels) {

                        if (travels == null) {
                            callback.onError(ApiError.local("Не удалось загрузить путешествия"));
                            return;
                        }

                        ApiCalls.enqueue(
                                api.getArchived(userId),
                                new ApiCallback<List<ArchivedResponse>>() {
                                    @Override
                                    public void onSuccess(List<ArchivedResponse> archived) {
                                        Set<Long> archivedIds = new HashSet<>();

                                        if (archived != null) {
                                            for (ArchivedResponse item : archived) {
                                                if (item.getTravelId() != null) {
                                                    archivedIds.add(item.getTravelId());
                                                }
                                            }
                                        }
                                        List<TravelListItemResponse> toArchive =
                                                new ArrayList<>();

                                        LocalDate today = LocalDate.now();

                                        for (TravelListItemResponse travel : travels) {

                                            if (travel.getId() == null ||
                                                    travel.getEndDate() == null) {
                                                continue;
                                            }

                                            boolean isFinished =
                                                    TEST_ARCHIVE_ALL_TRAVELS ||
                                                    travel.getEndDate().isBefore(today);

                                            boolean isNotArchived =
                                                    !archivedIds.contains(travel.getId());

                                            if (isFinished && isNotArchived) {
                                                toArchive.add(travel);
                                            }
                                        }

                                        // 4. Добавляем найденные путешествия.
                                        archiveNext(
                                                toArchive,
                                                0,
                                                archivedIds,
                                                travels,
                                                callback
                                        );
                                    }


                                    @Override
                                    public void onError(ApiError error) {
                                        callback.onError(error);
                                    }
                                }
                        );



                    }

                    @Override
                    public void onError(ApiError error) {
                        callback.onError(error);
                    }
                }

        );





    }

    /**
     * Последовательно добавляет путешествия в архив.
     * Последовательность нужна, чтобы не отправлять
     * множество запросов одновременно.
     */

    private void archiveNext(
            List<TravelListItemResponse> toArchive,
            int index,
            Set<Long> archivedIds,
            List<TravelListItemResponse> allTravels,
            ApiCallback<List<TravelListItemResponse>> callback
    ){
        if (index >= toArchive.size()){
            List<TravelListItemResponse> result = new ArrayList<>();

            for (TravelListItemResponse travel : allTravels){
                if (archivedIds.contains(travel.getId())){
                    result.add(travel);
                }
            }

            callback.onSuccess(result);
            return;
        }

        TravelListItemResponse travel = toArchive.get(index);

        ApiCalls.enqueue(
                api.createArchived(new CreateArchivedRequest(travel.getId())),
                new ApiCallback<ArchivedResponse>() {
                    @Override
                    public void onSuccess(ArchivedResponse response) {
                        archivedIds.add(travel.getId());
                        archiveNext(
                                toArchive,
                                index + 1,
                                archivedIds,
                                allTravels,
                                callback
                        );
                    }

                    @Override
                    public void onError(ApiError error) {
                        callback.onError(error);
                    }
                }
        );


    }

}
