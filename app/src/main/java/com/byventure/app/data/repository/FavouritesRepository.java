package com.byventure.app.data.repository;

import android.content.Context;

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
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class FavouritesRepository {

    private static volatile FavouritesRepository instance;

    private final ByVentureApi api;
    private final MutableLiveData<Set<Long>> favouriteIds =
            new MutableLiveData<>(Collections.emptySet());
    private final Set<Long> ids = new HashSet<>();

    private FavouritesRepository(Context context) {
        api = ApiClient.get(context).api();
    }

    public static FavouritesRepository get(Context context) {
        if (instance == null) {
            instance = new FavouritesRepository(context.getApplicationContext());
        }
        return instance;
    }

    public LiveData<Set<Long>> getFavouriteIds() {
        return favouriteIds;
    }

    public Set<Long> currentIds() {
        return new HashSet<>(ids);
    }

    public void removePublicationId(long publicationId) {
        ids.remove(publicationId);
        publish();
    }

    public void refreshFavourites(Long userId, ApiCallback<Set<Long>> callback) {
        ApiCalls.enqueue(api.getFavourites(userId), new ApiCallback<List<FavouriteResponse>>() {
            @Override
            public void onSuccess(List<FavouriteResponse> data) {
                ids.clear();
                for (FavouriteResponse item : data) {
                    ids.add(item.getPublicationId());
                }
                publish();
                callback.onSuccess(currentIds());
            }

            @Override
            public void onError(ApiError error) {
                callback.onError(error);
            }
        });
    }

    public void loadFavouritePublications(Long userId,
                                          ApiCallback<List<PublicationResponse>> callback) {
        ApiCalls.enqueue(api.getFavourites(userId), new ApiCallback<List<FavouriteResponse>>() {
            @Override
            public void onSuccess(List<FavouriteResponse> data) {
                ids.clear();
                List<Long> orderedIds = new ArrayList<>();
                for (FavouriteResponse item : data) {
                    ids.add(item.getPublicationId());
                    orderedIds.add(item.getPublicationId());
                }
                publish();
                if (orderedIds.isEmpty()) {
                    callback.onSuccess(Collections.emptyList());
                    return;
                }
                loadPublications(orderedIds, 0, new ArrayList<>(), callback);
            }

            @Override
            public void onError(ApiError error) {
                callback.onError(error);
            }
        });
    }

    public void toggleFavourite(long publicationId, ApiCallback<Boolean> callback) {
        if (!ids.contains(publicationId)) {
            ApiCalls.enqueue(api.createFavourite(new CreateFavouriteRequest(publicationId)),
                    new ApiCallback<FavouriteResponse>() {
                        @Override
                        public void onSuccess(FavouriteResponse data) {
                            ids.add(publicationId);
                            publish();
                            callback.onSuccess(true);
                        }

                        @Override
                        public void onError(ApiError error) {
                            callback.onError(error);
                        }
                    });
        } else {
            ApiCalls.enqueueVoid(api.deleteFavourite(publicationId),
                    new ApiCallback<Void>() {
                        @Override
                        public void onSuccess(Void data) {
                            ids.remove(publicationId);
                            publish();
                            callback.onSuccess(false);
                        }

                        @Override
                        public void onError(ApiError error) {
                            callback.onError(error);
                        }
                    });
        }
    }

    private void loadPublications(List<Long> idsToLoad,
                                  int index,
                                  List<PublicationResponse> result,
                                  ApiCallback<List<PublicationResponse>> callback) {
        if (index >= idsToLoad.size()) {
            callback.onSuccess(result);
            return;
        }
        ApiCalls.enqueue(api.getPublication(idsToLoad.get(index)),
                new ApiCallback<PublicationResponse>() {
                    @Override
                    public void onSuccess(PublicationResponse data) {
                        result.add(data);
                        loadPublications(idsToLoad, index + 1, result, callback);
                    }

                    @Override
                    public void onError(ApiError error) {
                        callback.onError(error);
                    }
                });
    }

    private void publish() {
        favouriteIds.setValue(new HashSet<>(ids));
    }
}
