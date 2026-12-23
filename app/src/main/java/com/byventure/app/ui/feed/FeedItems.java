package com.byventure.app.ui.feed;

import android.content.Context;

import androidx.annotation.Nullable;

import com.byventure.app.R;
import com.byventure.app.data.remote.ApiError;
import com.byventure.app.data.remote.dto.response.PublicationResponse;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class FeedItems {

    private static final Map<String, String> DESCRIPTIONS = new HashMap<>();
    private static final Map<String, Integer> IMAGE_HEIGHTS = new HashMap<>();


    private FeedItems() {
    }

    public static List<FeedAdapter.TravelItem> fromPublications(
            List<PublicationResponse> publications
    ) {
        List<FeedAdapter.TravelItem> result = new ArrayList<>();
        for (PublicationResponse publication : publications) {
            result.add(fromPublication(publication));
        }
        return result;
    }

    public static FeedAdapter.TravelItem fromPublication(
            PublicationResponse publication
    ) {
        String title = publication.getTitle().trim();

        String description = publication.getDescription();
        if (description == null || description.trim().isEmpty()) {
            description = DESCRIPTIONS.get(title);
        }
        if (description == null) {
            description = "";
        }

        Integer height = IMAGE_HEIGHTS.get(title);
        int imageHeight = height == null ? 235 : height;

        return new FeedAdapter.TravelItem(
                publication.getId(),
                publication.getTravelId(),
                title,
                description,
                imageHeight,
                resolvePhotoUrl(publication)
        );
    }

    public static String resolvePhotoUrl(PublicationResponse publication) {
        if (publication.getCoverPhotoUrl() != null && !publication.getCoverPhotoUrl().isEmpty()) {
            return publication.getCoverPhotoUrl();
        }
        if (publication.getPhotos() != null && !publication.getPhotos().isEmpty()) {
            return publication.getPhotos().get(0);
        }
        return null;
    }

    /** Превращает ApiError в понятное пользователю сообщение или возвращает fallback. */
    public static String errorMessage(
            Context context,
            @Nullable ApiError error,
            String fallback
    ) {
        if (error == null) {
            return fallback;
        }
        if (error.isNetworkError()) {
            return context.getString(R.string.auth_error_network);
        }
        String message = error.getMessage();
        if (message != null && !message.trim().isEmpty()) {
            return message;
        }
        return fallback;
    }
}
