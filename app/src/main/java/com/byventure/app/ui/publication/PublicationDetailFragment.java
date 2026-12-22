package com.byventure.app.ui.publication;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.byventure.app.R;
import com.byventure.app.data.remote.ApiCallback;
import com.byventure.app.data.remote.ApiError;
import com.byventure.app.data.remote.dto.response.EventResponse;
import com.byventure.app.data.remote.dto.response.TicketResponse;
import com.byventure.app.data.remote.dto.response.TravelResponse;
import com.byventure.app.data.repository.TripRepository;
import com.byventure.app.databinding.FragmentPublicationDetailBinding;

import java.util.List;

/** Просмотр публикации из ленты, избранного или профиля. */
public class PublicationDetailFragment extends Fragment {

    private FragmentPublicationDetailBinding binding;
    private TripRepository tripRepository;

    private long travelId = -1L;
    @Nullable
    private String initialTitle;
    @Nullable
    private String initialDescription;
    private int requestGeneration = 0;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentPublicationDetailBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        Bundle args = getArguments();
        travelId = args == null ? -1L : args.getLong(PublicationExtras.ARG_TRAVEL_ID, -1L);
        initialTitle = args == null ? null : args.getString(PublicationExtras.ARG_TITLE);
        initialDescription = args == null ? null : args.getString(PublicationExtras.ARG_DESCRIPTION);

        tripRepository = new TripRepository(requireContext());

        binding.tvPublicationDetailTitle.setText(
                TripDetailRenderer.textOr(initialTitle, getString(R.string.profile_untitled)));

        if (initialDescription != null && !initialDescription.trim().isEmpty()) {
            binding.tvPublicationDetailDescription.setText(initialDescription);
            binding.tvPublicationDetailDescription.setTextColor(
                    ContextCompat.getColor(requireContext(), R.color.black));
        } else {
            binding.tvPublicationDetailDescription.setText(R.string.publication_description_empty);
            binding.tvPublicationDetailDescription.setTextColor(
                    ContextCompat.getColor(requireContext(), R.color.secondary_text));
        }

        loadTravelData();
    }

    /** Догружает даты поездки, события и билеты по travelId связанной публикации. */
    private void loadTravelData() {
        if (travelId <= 0L) {
            binding.tvPublicationDetailError.setVisibility(View.VISIBLE);
            return;
        }
        final int generation = ++requestGeneration;

        tripRepository.getTravel(travelId, new ApiCallback<TravelResponse>() {
            @Override
            public void onSuccess(TravelResponse travel) {
                if (binding == null || generation != requestGeneration) {
                    return;
                }
                if (travel != null) {
                    if ((initialTitle == null || initialTitle.trim().isEmpty())
                            && travel.getTitle() != null && !travel.getTitle().trim().isEmpty()) {
                        binding.tvPublicationDetailTitle.setText(travel.getTitle().trim());
                    }
                    String dates = TripDetailRenderer.formatDates(
                            travel.getStartDate(), travel.getEndDate());
                    if (!dates.isEmpty()) {
                        binding.tvPublicationDetailDates.setText(dates);
                        binding.tvPublicationDetailDates.setVisibility(View.VISIBLE);
                    }
                }
            }

            @Override
            public void onError(ApiError error) {
                if (binding == null || generation != requestGeneration) {
                    return;
                }
                binding.tvPublicationDetailError.setVisibility(View.VISIBLE);
            }
        });

        tripRepository.getEvents(travelId, new ApiCallback<List<EventResponse>>() {
            @Override
            public void onSuccess(List<EventResponse> data) {
                if (binding == null || generation != requestGeneration) {
                    return;
                }
                TripDetailRenderer.renderEvents(
                        binding.eventsContainer, binding.tvEventsEmpty, data);
            }

            @Override
            public void onError(ApiError error) {
                if (binding == null || generation != requestGeneration) {
                    return;
                }
                TripDetailRenderer.renderEvents(
                        binding.eventsContainer, binding.tvEventsEmpty, null);
            }
        });

        tripRepository.getTickets(travelId, new ApiCallback<List<TicketResponse>>() {
            @Override
            public void onSuccess(List<TicketResponse> data) {
                if (binding == null || generation != requestGeneration) {
                    return;
                }
                TripDetailRenderer.renderTickets(
                        binding.ticketsContainer, binding.tvTicketsEmpty, data);
            }

            @Override
            public void onError(ApiError error) {
                if (binding == null || generation != requestGeneration) {
                    return;
                }
                TripDetailRenderer.renderTickets(
                        binding.ticketsContainer, binding.tvTicketsEmpty, null);
            }
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
