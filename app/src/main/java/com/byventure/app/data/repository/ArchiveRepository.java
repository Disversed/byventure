package com.byventure.app.data.repository;

import android.content.Context;

import com.byventure.app.data.remote.ApiCallback;
import com.byventure.app.data.remote.ApiCalls;
import com.byventure.app.data.remote.ApiClient;
import com.byventure.app.data.remote.ApiError;
import com.byventure.app.data.remote.api.ByVentureApi;
import com.byventure.app.data.remote.dto.request.CreateArchivedRequest;
import com.byventure.app.data.remote.dto.response.ArchivedResponse;
import com.byventure.app.data.remote.dto.response.TravelListItemResponse;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class ArchiveRepository {

    private final ByVentureApi api;

    public ArchiveRepository(Context context) {
        api = ApiClient.get(context).api();
    }

    public void loadArchivedTravels(Long userId,
                                    ApiCallback<List<TravelListItemResponse>> callback) {
        ApiCalls.enqueue(api.getTravels(), new ApiCallback<List<TravelListItemResponse>>() {
            @Override
            public void onSuccess(List<TravelListItemResponse> travels) {
                ApiCalls.enqueue(api.getArchived(userId),
                        new ApiCallback<List<ArchivedResponse>>() {
                            @Override
                            public void onSuccess(List<ArchivedResponse> archived) {
                                Set<Long> archivedIds = new HashSet<>();
                                for (ArchivedResponse item : archived) {
                                    archivedIds.add(item.getTravelId());
                                }

                                List<TravelListItemResponse> toArchive = new ArrayList<>();
                                LocalDate today = LocalDate.now();
                                for (TravelListItemResponse travel : travels) {
                                    boolean isFinished = travel.getEndDate().isBefore(today);
                                    if (isFinished && !archivedIds.contains(travel.getId())) {
                                        toArchive.add(travel);
                                    }
                                }
                                archiveNext(toArchive, 0, archivedIds, travels, callback);
                            }

                            @Override
                            public void onError(ApiError error) {
                                callback.onError(error);
                            }
                        });
            }

            @Override
            public void onError(ApiError error) {
                callback.onError(error);
            }
        });
    }

    private void archiveNext(List<TravelListItemResponse> toArchive,
                             int index,
                             Set<Long> archivedIds,
                             List<TravelListItemResponse> allTravels,
                             ApiCallback<List<TravelListItemResponse>> callback) {
        if (index >= toArchive.size()) {
            List<TravelListItemResponse> result = new ArrayList<>();
            for (TravelListItemResponse travel : allTravels) {
                if (archivedIds.contains(travel.getId())) {
                    result.add(travel);
                }
            }
            callback.onSuccess(result);
            return;
        }

        TravelListItemResponse travel = toArchive.get(index);
        ApiCalls.enqueue(api.createArchived(new CreateArchivedRequest(travel.getId())),
                new ApiCallback<ArchivedResponse>() {
                    @Override
                    public void onSuccess(ArchivedResponse response) {
                        archivedIds.add(travel.getId());
                        archiveNext(toArchive, index + 1, archivedIds, allTravels, callback);
                    }

                    @Override
                    public void onError(ApiError error) {
                        callback.onError(error);
                    }
                });
    }
}
