package com.byventure.app.data.remote.dto.response;

import java.util.List;

/** Ответ GET /api/v1/publications, /api/v1/publications/{id}. */
public final class PublicationResponse {

    private Long id;
    private Long userId;
    private Long travelId;
    private String title;
    private String description;
    private String coverPhotoUrl;
    private List<String> photos;
    private String publishedAt;

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public Long getTravelId() { return travelId; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getCoverPhotoUrl() { return coverPhotoUrl; }
    public List<String> getPhotos() { return photos; }
    public String getPublishedAt() { return publishedAt; }
}
