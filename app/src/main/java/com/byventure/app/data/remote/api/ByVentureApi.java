package com.byventure.app.data.remote.api;

import com.byventure.app.data.remote.dto.request.CheckAvailabilityRequest;
import com.byventure.app.data.remote.dto.request.CreateTravelPlanRequest;
import com.byventure.app.data.remote.dto.request.LoginRequest;
import com.byventure.app.data.remote.dto.request.RegisterRequest;
import com.byventure.app.data.remote.dto.response.AuthResponse;
import com.byventure.app.data.remote.dto.response.BudgetCategoryResponse;
import com.byventure.app.data.remote.dto.response.CheckAvailabilityResponse;
import com.byventure.app.data.remote.dto.response.EventResponse;
import com.byventure.app.data.remote.dto.response.TicketResponse;
import com.byventure.app.data.remote.dto.response.TravelListItemResponse;
import com.byventure.app.data.remote.dto.response.TravelResponse;
import com.byventure.app.data.remote.dto.request.CreateArchivedRequest;
import com.byventure.app.data.remote.dto.response.ArchivedResponse;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.Path;

/**
 * HTTP-контракт серверной части ByVenture.
 *
 * Токен авторизации не передаётся вручную: ApiClient добавляет заголовок
 * Authorization: Bearer ... ко всем защищённым запросам автоматически
 * (см. ApiClient#authInterceptor).
 */
public interface ByVentureApi {

    // ---------- Авторизация ----------

    @POST("api/v1/auth/check-availability")
    Call<CheckAvailabilityResponse> checkAvailability(@Body CheckAvailabilityRequest request);

    @POST("api/v1/auth/register")
    Call<AuthResponse> register(@Body RegisterRequest request);

    @POST("api/v1/auth/login")
    Call<AuthResponse> login(@Body LoginRequest request);

    // ---------- Справочники ----------

    @GET("api/v1/budget-categories")
    Call<List<BudgetCategoryResponse>> getBudgetCategories();

    // ---------- Поездки ----------

    /** Создаёт поездку вместе с бюджетом, событиями и билетами одной транзакцией. */
    @POST("api/v1/travels/with-plan")
    Call<TravelResponse> createTravelPlan(@Body CreateTravelPlanRequest request);

    /**
     * Текущая поездка пользователя.
     * Если поездки нет, сервер отвечает 404 с кодом TRAVEL_NOT_FOUND.
     * Метод пригодится разработчику вкладки «Текущее путешествие».
     */
    @GET("api/v1/travels/current")
    Call<TravelResponse> getCurrentTravel();

    /** Все поездки пользователя (на будущее: архив/история). */
    @GET("api/v1/travels")
    Call<List<TravelListItemResponse>> getTravels();

    /** Поездка по id вместе с бюджетом и разбивкой по категориям. */
    @GET("api/v1/travels/{travelId}")
    Call<TravelResponse> getTravel(@Path("travelId") long travelId);

    /** События поездки. */
    @GET("api/v1/travels/{travelId}/events")
    Call<List<EventResponse>> getTravelEvents(@Path("travelId") long travelId);

    /** Билеты и брони поездки. */
    @GET("api/v1/travels/{travelId}/tickets")
    Call<List<TicketResponse>> getTravelTickets(@Path("travelId") long travelId);


    // ---------- Архив ----------

    /** Получение списка архивированных путешествий пользователя. */
    @GET("api/v1/archived/user/{userId}")
    Call<List<ArchivedResponse>> getArchived(
            @Path("userId") Long userId
    );

    /** Добавление путешествия в архив. */
    @POST("api/v1/archived")
    Call<ArchivedResponse> createArchived(
            @Body CreateArchivedRequest request
    );


}
