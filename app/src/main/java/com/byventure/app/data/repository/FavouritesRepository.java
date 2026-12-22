package com.byventure.app.data.repository;

import android.content.Context;
import android.os.Looper;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.byventure.app.data.remote.ApiCallback;
import com.byventure.app.data.remote.ApiCalls;
import com.byventure.app.data.remote.ApiClient;
import com.byventure.app.data.remote.ApiError;
import com.byventure.app.data.remote.api.ByVentureApi;
import com.byventure.app.data.remote.dto.request.CreateFavouriteRequest;
import com.byventure.app.data.remote.dto.response.FavouriteResponse;
import com.byventure.app.data.remote.dto.response.PublicationResponse;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Единый серверный источник избранного для ленты и профиля.
 *
 * Сервер остаётся источником истины: состояние обновляется из GET /favourites,
 * а добавление/удаление идёт через POST/DELETE. Для отзывчивости UI изменение
 * применяется оптимистично и откатывается, если сервер отклонил запрос.
 */
public final class FavouritesRepository {

    private static volatile FavouritesRepository instance;

    private final ByVentureApi api;
    private final MutableLiveData<Set<Long>> favouriteIds =
            new MutableLiveData<>(Collections.emptySet());

    private final Set<Long> ids = new HashSet<>();
    private final Map<Long, Boolean> pendingTargets = new HashMap<>();
    @Nullable
    private Long currentUserId;

    private FavouritesRepository(Context context) {
        api = ApiClient.get(context).api();
    }

    public static FavouritesRepository get(Context context) {
        if (instance == null) {
            synchronized (FavouritesRepository.class) {
                if (instance == null) {
                    instance = new FavouritesRepository(context.getApplicationContext());
                }
            }
        }
        return instance;
    }

    public LiveData<Set<Long>> getFavouriteIds() {
        return favouriteIds;
    }

    public Set<Long> currentIds() {
        return Collections.unmodifiableSet(new HashSet<>(ids));
    }

    /** Убирает удалённую публикацию из локального кэша избранного. */
    public void removePublicationId(long publicationId) {
        boolean changed = ids.remove(publicationId);
        pendingTargets.remove(publicationId);
        if (changed) {
            publish();
        }
    }

    /** При смене пользователя (в том числе после повторного входа) локальный кэш сбрасывается. */
    public void syncUser(@Nullable Long userId) {
        if (userId == null) {
            if (currentUserId != null || !ids.isEmpty() || !pendingTargets.isEmpty()) {
                currentUserId = null;
                ids.clear();
                pendingTargets.clear();
                publish();
            }
            return;
        }
        if (!userId.equals(currentUserId)) {
            currentUserId = userId;
            ids.clear();
            pendingTargets.clear();
            publish();
        }
    }

    /** Загружает актуальный набор избранных публикаций с сервера. */
    public void refreshFavourites(Long userId, ApiCallback<Set<Long>> callback) {
        syncUser(userId);
        ApiCalls.enqueue(api.getFavourites(userId), new ApiCallback<List<FavouriteResponse>>() {
            @Override
            public void onSuccess(List<FavouriteResponse> data) {
                if (!Objects.equals(userId, currentUserId)) {
                    return;
                }
                Set<Long> serverIds = new LinkedHashSet<>();
                if (data != null) {
                    for (FavouriteResponse item : data) {
                        if (item != null && item.getPublicationId() != null) {
                            serverIds.add(item.getPublicationId());
                        }
                    }
                }
                applyServerIds(serverIds);
                callback.onSuccess(currentIds());
            }

            @Override
            public void onError(ApiError error) {
                if (!Objects.equals(userId, currentUserId)) {
                    return;
                }
                callback.onError(error);
            }
        });
    }

    /** Загружает избранное как список публикаций для вкладки «Избранное». */
    public void loadFavouritePublications(Long userId,
                                          ApiCallback<List<PublicationResponse>> callback) {
        syncUser(userId);
        ApiCalls.enqueue(api.getFavourites(userId), new ApiCallback<List<FavouriteResponse>>() {
            @Override
            public void onSuccess(List<FavouriteResponse> data) {
                if (!Objects.equals(userId, currentUserId)) {
                    return;
                }
                List<Long> orderedIds = new ArrayList<>();
                Set<Long> unique = new LinkedHashSet<>();
                if (data != null) {
                    for (FavouriteResponse item : data) {
                        if (item != null && item.getPublicationId() != null
                                && unique.add(item.getPublicationId())) {
                            orderedIds.add(item.getPublicationId());
                        }
                    }
                }
                applyServerIds(unique);
                if (orderedIds.isEmpty()) {
                    callback.onSuccess(Collections.emptyList());
                    return;
                }
                loadPublicationsSequentially(userId, orderedIds, 0,
                        new ArrayList<>(), callback);
            }

            @Override
            public void onError(ApiError error) {
                if (!Objects.equals(userId, currentUserId)) {
                    return;
                }
                callback.onError(error);
            }
        });
    }

    /** Оптимистично переключает избранное и откатывает изменение при ошибке сервера. */
    public void toggleFavourite(@Nullable Long userId,
                                long publicationId,
                                ApiCallback<Boolean> callback) {
        if (userId == null) {
            callback.onError(ApiError.local("Не удалось определить пользователя"));
            return;
        }
        syncUser(userId);
        if (pendingTargets.containsKey(publicationId)) {
            callback.onError(ApiError.local("Операция уже выполняется"));
            return;
        }

        final boolean wasFavourite = ids.contains(publicationId);
        final boolean target = !wasFavourite;
        pendingTargets.put(publicationId, target);
        if (target) {
            ids.add(publicationId);
        } else {
            ids.remove(publicationId);
        }
        publish();

        if (target) {
            ApiCalls.enqueue(api.createFavourite(new CreateFavouriteRequest(publicationId)),
                    new ApiCallback<FavouriteResponse>() {
                        @Override
                        public void onSuccess(FavouriteResponse data) {
                            finishToggle(userId, publicationId, target, null, callback);
                        }

                        @Override
                        public void onError(ApiError error) {
                            finishToggle(userId, publicationId, target, error, callback);
                        }
                    });
        } else {
            ApiCalls.enqueueVoid(api.deleteFavourite(publicationId),
                    new ApiCallback<Void>() {
                        @Override
                        public void onSuccess(Void data) {
                            finishToggle(userId, publicationId, target, null, callback);
                        }

                        @Override
                        public void onError(ApiError error) {
                            finishToggle(userId, publicationId, target, error, callback);
                        }
                    });
        }
    }

    private void finishToggle(Long userId,
                              long publicationId,
                              boolean target,
                              @Nullable ApiError error,
                              ApiCallback<Boolean> callback) {
        if (!Objects.equals(userId, currentUserId)) {
            return;
        }
        pendingTargets.remove(publicationId);
        if (error != null) {
            if (target) {
                ids.remove(publicationId);
            } else {
                ids.add(publicationId);
            }
            publish();
            callback.onError(error);
            return;
        }
        callback.onSuccess(target);
    }

    private void applyServerIds(Set<Long> serverIds) {
        ids.clear();
        ids.addAll(serverIds);
        for (Map.Entry<Long, Boolean> pending : pendingTargets.entrySet()) {
            if (Boolean.TRUE.equals(pending.getValue())) {
                ids.add(pending.getKey());
            } else {
                ids.remove(pending.getKey());
            }
        }
        publish();
    }

    private void loadPublicationsSequentially(Long userId,
                                              List<Long> idsToLoad,
                                              int index,
                                              List<PublicationResponse> result,
                                              ApiCallback<List<PublicationResponse>> callback) {
        if (!Objects.equals(userId, currentUserId)) {
            return;
        }
        if (index >= idsToLoad.size()) {
            callback.onSuccess(result);
            return;
        }

        long publicationId = idsToLoad.get(index);
        ApiCalls.enqueue(api.getPublication(publicationId),
                new ApiCallback<PublicationResponse>() {
                    @Override
                    public void onSuccess(PublicationResponse data) {
                        if (!Objects.equals(userId, currentUserId)) {
                            return;
                        }
                        if (data != null) {
                            result.add(data);
                        }
                        loadPublicationsSequentially(userId, idsToLoad, index + 1,
                                result, callback);
                    }

                    @Override
                    public void onError(ApiError error) {
                        if (!Objects.equals(userId, currentUserId)) {
                            return;
                        }
                        if (error.getHttpStatus() == 404
                                || "PUBLICATION_NOT_FOUND".equals(error.getCode())) {
                            loadPublicationsSequentially(userId, idsToLoad, index + 1,
                                    result, callback);
                            return;
                        }
                        callback.onError(error);
                    }
                });
    }

    private void publish() {
        Set<Long> copy = Collections.unmodifiableSet(new HashSet<>(ids));
        if (Looper.myLooper() == Looper.getMainLooper()) {
            favouriteIds.setValue(copy);
        } else {
            favouriteIds.postValue(copy);
        }
    }
}
