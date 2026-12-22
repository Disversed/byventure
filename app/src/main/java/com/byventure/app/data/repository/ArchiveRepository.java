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

/**
 * Загрузка архива пользователя и автоматическое добавление завершённых
 * путешествий в архив. Не изменяет существующий TripRepository.
 */
public final class ArchiveRepository {

    private static final boolean TEST_ARCHIVE_ALL_TRAVELS = true;

    private final ByVentureApi api;

    public ArchiveRepository(Context context) {
        api = ApiClient.get(context).api();
    }

    /**
     * Получает все поездки и архив пользователя, затем последовательно отправляет
     * незаархивированные завершённые поездки в архив и возвращает итоговый список.
     */
    public void loadArchivedTravels(Long userId,
                                    ApiCallback<List<TravelListItemResponse>> callback) {
        if (userId == null) {
            callback.onError(ApiError.local("Не удалось определить пользователя"));
            return;
        }

        ApiCalls.enqueue(
                api.getTravels(),
                new ApiCallback<List<TravelListItemResponse>>() {
                    @Override
                    public void onSuccess(List<TravelListItemResponse> travels) {
                        if (travels == null) {
                            callback.onError(ApiError.local("Не удалось загрузить путешествия"));
                            return;
                        }

                        ApiCalls.enqueue(
                                api.getArchived(userId),
                                new ApiCallback<List<ArchivedResponse>>() {
                                    @Override
                                    public void onSuccess(List<ArchivedResponse> archived) {
                                        Set<Long> archivedIds = new HashSet<>();
                                        if (archived != null) {
                                            for (ArchivedResponse item : archived) {
                                                if (item.getTravelId() != null) {
                                                    archivedIds.add(item.getTravelId());
                                                }
                                            }
                                        }

                                        List<TravelListItemResponse> toArchive = new ArrayList<>();
                                        LocalDate today = LocalDate.now();
                                        for (TravelListItemResponse travel : travels) {
                                            if (travel.getId() == null
                                                    || travel.getEndDate() == null) {
                                                continue;
                                            }
                                            boolean isFinished =
                                                    TEST_ARCHIVE_ALL_TRAVELS
                                                            || travel.getEndDate().isBefore(today);
                                            boolean isNotArchived =
                                                    !archivedIds.contains(travel.getId());
                                            if (isFinished && isNotArchived) {
                                                toArchive.add(travel);
                                            }
                                        }

                                        archiveNext(toArchive, 0, archivedIds, travels, callback);
                                    }

                                    @Override
                                    public void onError(ApiError error) {
                                        callback.onError(error);
                                    }
                                }
                        );
                    }

                    @Override
                    public void onError(ApiError error) {
                        callback.onError(error);
                    }
                }
        );
    }

    /** Рекурсивно архивирует следующую поездку из очереди, чтобы не слать запросы одновременно. */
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
        ApiCalls.enqueue(
                api.createArchived(new CreateArchivedRequest(travel.getId())),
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
                }
        );
    }
}
