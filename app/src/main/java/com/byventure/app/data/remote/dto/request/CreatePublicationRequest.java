package com.byventure.app.data.remote.dto.request;

import java.util.List;

/** Тело запроса POST /api/v1/publications. */
public final class CreatePublicationRequest {

    private final Long travelId;
    private final String title;
    private final String description;
    private final String coverPhotoUrl;
    private final List<String> photos;

    public CreatePublicationRequest(Long travelId,
                                    String title,
                                    String description,
                                    String coverPhotoUrl,
                                    List<String> photos) {
        this.travelId = travelId;
        this.title = title;
        this.description = description;
        this.coverPhotoUrl = coverPhotoUrl;
        this.photos = photos;
    }

    public Long getTravelId() {
        return travelId;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public String getCoverPhotoUrl() {
        return coverPhotoUrl;
    }

    public List<String> getPhotos() {
        return photos;
    }
}
