package com.byventure.app.data.remote.api;

import com.byventure.app.data.remote.dto.request.CheckAvailabilityRequest;
import com.byventure.app.data.remote.dto.request.CreateArchivedRequest;
import com.byventure.app.data.remote.dto.request.CreateEventRequest;
import com.byventure.app.data.remote.dto.request.CreateExpenseRequest;
import com.byventure.app.data.remote.dto.request.CreateFavouriteRequest;
import com.byventure.app.data.remote.dto.request.CreatePublicationRequest;
import com.byventure.app.data.remote.dto.request.CreateTicketRequest;
import com.byventure.app.data.remote.dto.request.CreateTravelPlanRequest;
import com.byventure.app.data.remote.dto.request.LoginRequest;
import com.byventure.app.data.remote.dto.request.RegisterRequest;
import com.byventure.app.data.remote.dto.request.UpdateBudgetRequest;
import com.byventure.app.data.remote.dto.request.UpdateEventRequest;
import com.byventure.app.data.remote.dto.request.UpdateExpenseRequest;
import com.byventure.app.data.remote.dto.request.UpdateProfileRequest;
import com.byventure.app.data.remote.dto.request.UpdateTicketRequest;
import com.byventure.app.data.remote.dto.request.UpdateTravelRequest;
import com.byventure.app.data.remote.dto.response.ArchivedResponse;
import com.byventure.app.data.remote.dto.response.AuthResponse;
import com.byventure.app.data.remote.dto.response.BudgetCategoryResponse;
import com.byventure.app.data.remote.dto.response.BudgetResponse;
import com.byventure.app.data.remote.dto.response.CheckAvailabilityResponse;
import com.byventure.app.data.remote.dto.response.EventResponse;
import com.byventure.app.data.remote.dto.response.ExpenseResponse;
import com.byventure.app.data.remote.dto.response.FavouriteResponse;
import com.byventure.app.data.remote.dto.response.PageResponse;
import com.byventure.app.data.remote.dto.response.PublicationResponse;
import com.byventure.app.data.remote.dto.response.TicketResponse;
import com.byventure.app.data.remote.dto.response.TravelListItemResponse;
import com.byventure.app.data.remote.dto.response.TravelResponse;
import com.byventure.app.data.remote.dto.response.UploadResponse;
import com.byventure.app.data.remote.dto.response.UserResponse;

import java.util.List;

import okhttp3.MultipartBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.Multipart;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Part;
import retrofit2.http.Path;
import retrofit2.http.Query;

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

    @PUT("api/v1/profile")
    Call<UserResponse> updateProfile(@Body UpdateProfileRequest request);

    @Multipart
    @POST("api/v1/images/upload")
    Call<UploadResponse> uploadImage(@Part MultipartBody.Part file);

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
     */
    @GET("api/v1/travels/current")
    Call<TravelResponse> getCurrentTravel();

    /** Все поездки пользователя (на будущее: архив/история). */
    @GET("api/v1/travels")
    Call<List<TravelListItemResponse>> getTravels();

    @GET("api/v1/travels/{travelId}")
    Call<TravelResponse> getTravel(@Path("travelId") long travelId);

    @PUT("api/v1/travels/{travelId}")
    Call<TravelResponse> updateTravel(@Path("travelId") long travelId,
                                      @Body UpdateTravelRequest request);

    @DELETE("api/v1/travels/{travelId}")
    Call<Void> deleteTravel(@Path("travelId") long travelId);

    // ---------- Бюджет и траты ----------

    @GET("api/v1/travels/{travelId}/budget")
    Call<BudgetResponse> getBudget(@Path("travelId") long travelId);

    @PUT("api/v1/travels/{travelId}/budget")
    Call<BudgetResponse> updateBudget(@Path("travelId") long travelId,
                                      @Body UpdateBudgetRequest request);

    @GET("api/v1/travels/{travelId}/expenses")
    Call<List<ExpenseResponse>> getExpenses(@Path("travelId") long travelId);

    @POST("api/v1/travels/{travelId}/expenses")
    Call<ExpenseResponse> createExpense(@Path("travelId") long travelId,
                                        @Body CreateExpenseRequest request);

    @PUT("api/v1/travels/{travelId}/expenses/{expenseId}")
    Call<ExpenseResponse> updateExpense(@Path("travelId") long travelId,
                                        @Path("expenseId") long expenseId,
                                        @Body UpdateExpenseRequest request);

    @DELETE("api/v1/travels/{travelId}/expenses/{expenseId}")
    Call<Void> deleteExpense(@Path("travelId") long travelId,
                             @Path("expenseId") long expenseId);

    // ---------- События ----------

    @GET("api/v1/travels/{travelId}/events")
    Call<List<EventResponse>> getEvents(@Path("travelId") long travelId);

    @POST("api/v1/travels/{travelId}/events")
    Call<EventResponse> createEvent(@Path("travelId") long travelId,
                                    @Body CreateEventRequest request);

    @PUT("api/v1/travels/{travelId}/events/{eventId}")
    Call<EventResponse> updateEvent(@Path("travelId") long travelId,
                                    @Path("eventId") long eventId,
                                    @Body UpdateEventRequest request);

    @DELETE("api/v1/travels/{travelId}/events/{eventId}")
    Call<Void> deleteEvent(@Path("travelId") long travelId,
                           @Path("eventId") long eventId);

    // ---------- Билеты и брони ----------

    @GET("api/v1/travels/{travelId}/tickets")
    Call<List<TicketResponse>> getTickets(@Path("travelId") long travelId);

    @POST("api/v1/travels/{travelId}/tickets")
    Call<TicketResponse> createTicket(@Path("travelId") long travelId,
                                      @Body CreateTicketRequest request);

    @PUT("api/v1/travels/{travelId}/tickets/{ticketId}")
    Call<TicketResponse> updateTicket(@Path("travelId") long travelId,
                                      @Path("ticketId") long ticketId,
                                      @Body UpdateTicketRequest request);

    @DELETE("api/v1/travels/{travelId}/tickets/{ticketId}")
    Call<Void> deleteTicket(@Path("travelId") long travelId,
                            @Path("ticketId") long ticketId);

    // ---------- Архив ----------

    /** Получение списка архивированных путешествий пользователя. */
    @GET("api/v1/archived/user/{userId}")
    Call<List<ArchivedResponse>> getArchived(@Path("userId") Long userId);

    /** Добавление путешествия в архив. */
    @POST("api/v1/archived")
    Call<ArchivedResponse> createArchived(@Body CreateArchivedRequest request);

    // ---------- Публикации ----------
    @GET("api/v1/publications")
    Call<PageResponse<PublicationResponse>> getPublications(
            @Query("page") int page,
            @Query("size") int size
    );

    @GET("api/v1/publications/{id}")
    Call<PublicationResponse> getPublication(@Path("id") long id);

    @POST("api/v1/publications")
    Call<PublicationResponse> createPublication(@Body CreatePublicationRequest request);

    @GET("api/v1/publications/user/{userId}")
    Call<List<PublicationResponse>> getUserPublications(@Path("userId") long userId);

    @DELETE("api/v1/publications/{id}")
    Call<Void> deletePublication(@Path("id") long id);

    // ---------- Избранное ----------
    @GET("api/v1/favourites/user/{userId}")
    Call<List<FavouriteResponse>> getFavourites(@Path("userId") long userId);
    @POST("api/v1/favourites")
    Call<FavouriteResponse> createFavourite(@Body CreateFavouriteRequest request);

    @DELETE("api/v1/favourites/{publicationId}")
    Call<Void> deleteFavourite(@Path("publicationId") long publicationId);
}
