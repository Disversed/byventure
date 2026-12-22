package com.byventure.app.ui.feed;

import android.app.Application;
import android.content.Context;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.byventure.app.R;
import com.byventure.app.data.remote.ApiCallback;
import com.byventure.app.data.remote.ApiError;
import com.byventure.app.data.remote.dto.response.PageResponse;
import com.byventure.app.data.remote.dto.response.PublicationResponse;
import com.byventure.app.data.repository.FavouritesRepository;
import com.byventure.app.data.repository.FeedRepository;

import java.util.Collections;
import java.util.List;
import java.util.Set;

/**
 * ViewModel ленты: загружает публикации с сервера, хранит состояние загрузки/ошибки
 * и синхронизирует избранное через FavouritesRepository.
 */
public class FeedViewModel extends AndroidViewModel {

    private static final int FEED_PAGE = 0;
    private static final int FEED_PAGE_SIZE = 50;

    private final FeedRepository feedRepository;
    private final FavouritesRepository favouritesRepository;

    private final MutableLiveData<List<FeedAdapter.TravelItem>> items =
            new MutableLiveData<>(Collections.emptyList());
    private final MutableLiveData<Boolean> loading = new MutableLiveData<>(false);
    private final MutableLiveData<String> error = new MutableLiveData<>(null);
    private final LiveData<Set<Long>> favouriteIds;

    private boolean feedLoaded = false;
    private boolean loadingValue = false;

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

    public LiveData<String> getError() {
        return error;
    }

    public LiveData<Set<Long>> getFavouriteIds() {
        return favouriteIds;
    }

    public boolean isFeedLoaded() {
        return feedLoaded;
    }

    public boolean isLoading() {
        return loadingValue;
    }

    /** Загружает первую страницу публикаций; forceRefresh игнорирует локальный кэш. */
    public void loadFeed(boolean forceRefresh) {
        if (loadingValue) {
            return;
        }
        if (feedLoaded && !forceRefresh) {
            return;
        }

        Long userId = feedRepository.getCurrentUserId();
        favouritesRepository.syncUser(userId);

        loadingValue = true;
        loading.setValue(true);
        error.setValue(null);

        feedRepository.loadFeed(
                FEED_PAGE,
                FEED_PAGE_SIZE,
                new ApiCallback<PageResponse<PublicationResponse>>() {
                    @Override
                    public void onSuccess(
                            @Nullable PageResponse<PublicationResponse> page
                    ) {
                        List<PublicationResponse> publications =
                                page == null ? null : page.getItems();
                        feedLoaded = true;
                        loadingValue = false;
                        loading.setValue(false);
                        items.setValue(FeedItems.fromPublications(publications));
                    }

                    @Override
                    public void onError(ApiError apiError) {
                        loadingValue = false;
                        loading.setValue(false);
                        error.setValue(FeedItems.errorMessage(
                                getApplication(),
                                apiError,
                                getApplication().getString(R.string.feed_error)
                        ));
                    }
                }
        );
    }

    /** Обновляет набор избранных публикаций с сервера для подсветки закладок. */
    public void refreshFavourites() {
        Long userId = feedRepository.getCurrentUserId();
        if (userId == null) {
            favouritesRepository.syncUser(null);
            return;
        }
        favouritesRepository.refreshFavourites(userId, new ApiCallback<Set<Long>>() {
            @Override
            public void onSuccess(@Nullable Set<Long> data) {
                // Состояние уже опубликовано в favouriteIds.
            }

            @Override
            public void onError(ApiError apiError) {
                // Лента остаётся доступной; ошибки действий показываются при нажатии.
            }
        });
    }

    /** Переключает избранное для конкретной публикации и возвращает новое состояние в callback. */
    public void toggleFavourite(long publicationId, ApiCallback<Boolean> callback) {
        Long userId = feedRepository.getCurrentUserId();
        favouritesRepository.toggleFavourite(userId, publicationId, callback);
    }

    /** Сбрасывает текст ошибки после показа пользователю. */
    public void clearError() {
        error.setValue(null);
    }
}
