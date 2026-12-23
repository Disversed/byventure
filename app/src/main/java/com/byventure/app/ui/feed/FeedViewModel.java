package com.byventure.app.ui.feed;

import android.app.Application;
import android.content.Context;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.byventure.app.data.remote.ApiCallback;
import com.byventure.app.data.remote.ApiError;
import com.byventure.app.data.remote.dto.response.PageResponse;
import com.byventure.app.data.remote.dto.response.PublicationResponse;
import com.byventure.app.data.repository.FavouritesRepository;
import com.byventure.app.data.repository.FeedRepository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

public class FeedViewModel extends AndroidViewModel {

    private static final int FEED_PAGE = 0;
    private static final int FEED_PAGE_SIZE = 50;

    private final FeedRepository feedRepository;
    private final FavouritesRepository favouritesRepository;

    private final MutableLiveData<List<FeedAdapter.TravelItem>> items =
            new MutableLiveData<>(Collections.emptyList());
    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final LiveData<Set<Long>> favouriteIds;

    public FeedViewModel(@NonNull Application application) {
        super(application);
        Context context = application.getApplicationContext();
        feedRepository = new FeedRepository(context);
        favouritesRepository = FavouritesRepository.get(context);
        favouriteIds = favouritesRepository.getFavouriteIds();
    }

    public LiveData<List<FeedAdapter.TravelItem>> getItems() {
        return items;
    }

    public LiveData<Boolean> getLoading() {
        return loading;
    }

    public LiveData<Set<Long>> getFavouriteIds() {
        return favouriteIds;
    }

    public void loadFeed() {
        loading.setValue(true);
        feedRepository.loadFeed(FEED_PAGE, FEED_PAGE_SIZE,
                new ApiCallback<PageResponse<PublicationResponse>>() {
                    @Override
                    public void onSuccess(PageResponse<PublicationResponse> page) {
                        loading.setValue(false);
                        items.setValue(FeedItems.fromPublications(page.getItems()));
                    }

                    @Override
                    public void onError(ApiError apiError) {
                        loading.setValue(false);
                    }
                });
    }

    public void refreshFavourites() {
        Long userId = feedRepository.getCurrentUserId();
        favouritesRepository.refreshFavourites(userId, new ApiCallback<Set<Long>>() {
            @Override
            public void onSuccess(Set<Long> data) {
            }

            @Override
            public void onError(ApiError apiError) {
            }
        });
    }

    public void toggleFavourite(long publicationId, ApiCallback<Boolean> callback) {
        favouritesRepository.toggleFavourite(publicationId, callback);
    }
}
