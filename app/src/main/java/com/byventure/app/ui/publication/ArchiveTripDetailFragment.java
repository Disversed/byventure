package com.byventure.app.ui.publication;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.byventure.app.R;
import com.byventure.app.data.remote.ApiCallback;
import com.byventure.app.data.remote.ApiError;
import com.byventure.app.data.remote.dto.response.EventResponse;
import com.byventure.app.data.remote.dto.response.TicketResponse;
import com.byventure.app.data.remote.dto.response.TravelResponse;
import com.byventure.app.data.repository.TripRepository;
import com.byventure.app.databinding.FragmentArchiveTripDetailBinding;

import java.util.List;

/** Детали архивной поездки с переходом к созданию публикации. */
public class ArchiveTripDetailFragment extends Fragment {

    private FragmentArchiveTripDetailBinding binding;
    private TripRepository tripRepository;

    private long travelId = -1L;
    @Nullable
    private String currentTitle;
    private int requestGeneration = 0;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentArchiveTripDetailBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        Bundle args = getArguments();
        travelId = args == null ? -1L : args.getLong(PublicationExtras.ARG_TRAVEL_ID, -1L);
        currentTitle = args == null ? null : args.getString(PublicationExtras.ARG_TITLE);

        tripRepository = new TripRepository(requireContext());
        binding.tvArchiveDetailTitle.setText(
                TripDetailRenderer.textOr(currentTitle, getString(R.string.profile_trip_fallback)));

        binding.btnArchivePublish.setOnClickListener(v -> openPublishScreen());
        loadTravelData();
    }

    /** Открывает экран создания публикации для текущего архивного путешествия. */
    private void openPublishScreen() {
        if (travelId <= 0L) {
            return;
        }
        Bundle args = new Bundle();
        args.putLong(PublicationExtras.ARG_TRAVEL_ID, travelId);
        if (currentTitle != null && !currentTitle.trim().isEmpty()) {
            args.putString(PublicationExtras.ARG_TITLE, currentTitle);
        }
        NavHostFragment.findNavController(this)
                .navigate(R.id.action_archiveTripDetailFragment_to_publishTravelFragment, args);
    }

    /** Загружает данные поездки, её события и билеты для карточки архивного путешествия. */
    private void loadTravelData() {
        if (travelId <= 0L) {
            binding.tvArchiveDetailError.setVisibility(View.VISIBLE);
            return;
        }
        final int generation = ++requestGeneration;

        tripRepository.getTravel(travelId, new ApiCallback<TravelResponse>() {
            @Override
            public void onSuccess(TravelResponse travel) {
                if (binding == null || generation != requestGeneration) {
                    return;
                }
                if (travel == null) {
                    return;
                }
                if (travel.getTitle() != null && !travel.getTitle().trim().isEmpty()) {
                    currentTitle = travel.getTitle().trim();
                    binding.tvArchiveDetailTitle.setText(currentTitle);
                }
                String dates = TripDetailRenderer.formatDates(
                        travel.getStartDate(), travel.getEndDate());
                if (!dates.isEmpty()) {
                    binding.tvArchiveDetailDates.setText(dates);
                    binding.tvArchiveDetailDates.setVisibility(View.VISIBLE);
                }
                if (travel.getDurationDays() > 0) {
                    binding.tvArchiveDetailDuration.setText(
                            getString(R.string.publication_detail_duration, travel.getDurationDays()));
                    binding.tvArchiveDetailDuration.setVisibility(View.VISIBLE);
                }
            }

            @Override
            public void onError(ApiError error) {
                if (binding == null || generation != requestGeneration) {
                    return;
                }
                binding.tvArchiveDetailError.setVisibility(View.VISIBLE);
            }
        });

        tripRepository.getEvents(travelId, new ApiCallback<List<EventResponse>>() {
            @Override
            public void onSuccess(List<EventResponse> data) {
                if (binding == null || generation != requestGeneration) {
                    return;
                }
                TripDetailRenderer.renderEvents(
                        binding.archiveEventsContainer, binding.tvArchiveEventsEmpty, data);
            }

            @Override
            public void onError(ApiError error) {
                if (binding == null || generation != requestGeneration) {
                    return;
                }
                TripDetailRenderer.renderEvents(
                        binding.archiveEventsContainer, binding.tvArchiveEventsEmpty, null);
            }
        });

        tripRepository.getTickets(travelId, new ApiCallback<List<TicketResponse>>() {
            @Override
            public void onSuccess(List<TicketResponse> data) {
                if (binding == null || generation != requestGeneration) {
                    return;
                }
                TripDetailRenderer.renderTickets(
                        binding.archiveTicketsContainer, binding.tvArchiveTicketsEmpty, data);
            }

            @Override
            public void onError(ApiError error) {
                if (binding == null || generation != requestGeneration) {
                    return;
                }
                TripDetailRenderer.renderTickets(
                        binding.archiveTicketsContainer, binding.tvArchiveTicketsEmpty, null);
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
