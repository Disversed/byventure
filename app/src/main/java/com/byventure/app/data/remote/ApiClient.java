package com.byventure.app.data.remote;

import android.content.Context;

import androidx.annotation.NonNull;

import com.byventure.app.BuildConfig;
import com.byventure.app.data.remote.api.ByVentureApi;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializer;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.TimeUnit;

import okhttp3.Interceptor;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/**
 * СИНГЛТОН
 * Единственный экземпляр Retrofit и SessionManager на всё приложение.
 * Базовый адрес задаётся в app/build.gradle.kts (BuildConfig.API_BASE_URL).
 */
public final class ApiClient {

    private static volatile ApiClient instance;

    private final ByVentureApi api;
    private final SessionManager sessionManager;
    private static final Gson GSON = createGson();

    public static ApiClient get(@NonNull Context context) {
        if (instance == null) {
            synchronized (ApiClient.class) {
                if (instance == null) {
                    instance = new ApiClient(context.getApplicationContext());
                }
            }
        }
        return instance;
    }

    private ApiClient(Context context) {
        sessionManager = new SessionManager(context);

        OkHttpClient httpClient = new OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .addInterceptor(authInterceptor())
                .build();

        Retrofit retrofit = new Retrofit.Builder()
                .baseUrl(BuildConfig.API_BASE_URL)
                .client(httpClient)
                .addConverterFactory(GsonConverterFactory.create(GSON))
                .build();

        api = retrofit.create(ByVentureApi.class);
    }

    public ByVentureApi api() {
        return api;
    }

    public SessionManager sessionManager() {
        return sessionManager;
    }

    public static Gson gson() {
        return GSON;
    }

    /**
     * Добавляет Authorization: Bearer <token> к защищённым запросам.
     * Запросы /api/v1/auth/** идут без токена: иначе неверный пароль при входе
     * выглядел бы как «истёкшая сессия» и выбрасывал бы на экран входа повторно.
     */
    private Interceptor authInterceptor() {
        return chain -> {
            Request original = chain.request(); // это запрос К СЕРВЕРУ, который формируется на телефоне
            String path = original.url().encodedPath(); // забираю URL

            // добавляет заголовок обычный (что внутри json)
            Request request = original.newBuilder()
                    .header("Accept", "application/json")
                    .build();


            // Проверяется, auth-эндпоинт это или нет
            // Если путь начинается с /api/v1/auth/ (login, register, check-availability), токен не добавляется.
            boolean authEndpoint = path.startsWith("/api/v1/auth/");
            if (!authEndpoint) {
                // Для всех остальных запросов читается токен (который сохранен на телефон).
                // sessionManager.getToken() берёт его из SharedPreferences (byventure_session).
                // Если токен есть, добавляется заголовок:
                String token = sessionManager.getToken();
                if (token != null) {
                    request = request.newBuilder()
                            .header("Authorization", "Bearer " + token)
                            .build();
                }
            }

//          Вручную отправляю запрос к серверу и ТУТ ЖЕ ПОЛУЧАЮ ОТВЕТ
            Response response = chain.proceed(request);

            // 401 на запрос, который шёл с токеном, означает, что сессия отозвана.
            // На 401 при входе (неверный пароль) реакции нет.
            if (response.code() == 401 && request.header("Authorization") != null) {
                sessionManager.handleUnauthorized();
                // ЕСЛИ 401 - меняю LiveData-состояние unauthorizedEvent - оно триггерить экраны
                // НА ЭТОМ УРОВНЕ УЖЕ ТУТ ВЫКИДЫВАЮ ЮЗЕРА НА АВТОРИЗАЦИЮ
            }

            return response;
        };
    }

    private static Gson createGson() {
        return new GsonBuilder()
                .registerTypeAdapter(LocalDate.class,
                        (JsonSerializer<LocalDate>) (src, type, context) ->
                                new JsonPrimitive(src.format(DateTimeFormatter.ISO_LOCAL_DATE)))
                .registerTypeAdapter(LocalDate.class,
                        (JsonDeserializer<LocalDate>) (json, type, context) ->
                                LocalDate.parse(json.getAsString(), DateTimeFormatter.ISO_LOCAL_DATE))
                .registerTypeAdapter(LocalTime.class,
                        (JsonSerializer<LocalTime>) (src, type, context) ->
                                new JsonPrimitive(src.format(DateTimeFormatter.ISO_LOCAL_TIME)))
                .registerTypeAdapter(LocalTime.class,
                        (JsonDeserializer<LocalTime>) (json, type, context) ->
                                LocalTime.parse(json.getAsString(), DateTimeFormatter.ISO_LOCAL_TIME))
                // Instant приходит с сервера в UTC (createdAt/updatedAt): "2026-12-15T22:32:57.267358Z".
                // Без явного адаптера Gson пытается разбирать внутренние поля java.time.Instant и падает.
                .registerTypeAdapter(Instant.class,
                        (JsonSerializer<Instant>) (src, type, context) ->
                                new JsonPrimitive(src.toString()))
                .registerTypeAdapter(Instant.class,
                        (JsonDeserializer<Instant>) (json, type, context) ->
                                Instant.parse(json.getAsString()))
                .create();
    }
}
