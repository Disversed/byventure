package com.byventure.app.data.repository;

import android.content.Context;

import androidx.annotation.Nullable;

import com.byventure.app.data.remote.ApiCallback;
import com.byventure.app.data.remote.ApiCalls;
import com.byventure.app.data.remote.ApiClient;
import com.byventure.app.data.remote.SessionManager;
import com.byventure.app.data.remote.api.ByVentureApi;
import com.byventure.app.data.remote.dto.request.CreatePublicationRequest;
import com.byventure.app.data.remote.dto.response.PageResponse;
import com.byventure.app.data.remote.dto.response.PublicationResponse;
import com.byventure.app.data.remote.dto.response.UserResponse;

import java.util.List;

/** Загрузка публикаций ленты, публикаций профиля и операции с ними. */
public final class FeedRepository {

    private final ByVentureApi api;
    private final SessionManager sessionManager;

    public FeedRepository(Context context) {
        ApiClient client = ApiClient.get(context);
        api = client.api();
        sessionManager = client.sessionManager();
    }

    /** Возвращает id авторизованного пользователя из локальной сессии. */
    @Nullable
    public Long getCurrentUserId() {
        UserResponse user = sessionManager.getUser();
        return user == null ? null : user.getId();
    }

    /** Загружает страницу публикаций других пользователей для ленты. */
    public void loadFeed(int page, int size,
                         ApiCallback<PageResponse<PublicationResponse>> callback) {
        ApiCalls.enqueue(api.getPublications(page, size), callback);
    }

    /** Публикации только указанного пользователя (владельца профиля). */
    public void loadUserPublications(long userId,
                                     ApiCallback<List<PublicationResponse>> callback) {
        ApiCalls.enqueue(api.getUserPublications(userId), callback);
    }

    /** Отправляет запрос на создание публикации для существующего путешествия. */
    public void createPublication(CreatePublicationRequest request,
                                  ApiCallback<PublicationResponse> callback) {
        ApiCalls.enqueue(api.createPublication(request), callback);
    }

    /** Удаляет собственную публикацию на сервере (ответ 204 без тела). */
    public void deletePublication(long publicationId, ApiCallback<Void> callback) {
        ApiCalls.enqueueVoid(api.deletePublication(publicationId), callback);
    }
}
