package com.byventure.app.ui.publication;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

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
import com.byventure.app.ui.common.RemoteImageLoader;

import java.util.List;

/** Детали опубликованного путешествия с вкладками «Описание», «Маршрут», «События». */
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
        String photoUrl = args == null ? null : args.getString(PublicationExtras.ARG_PHOTO_URL);

        tripRepository = new TripRepository(requireContext());
        RemoteImageLoader.bind(binding.ivPublicationDetailPhoto, photoUrl);

        String title = TripDetailRenderer.textOr(
                initialTitle, getString(R.string.profile_untitled));
        binding.tvPublicationDetailTitle.setText(title);
        setToolbarTitle(title);

        if (initialDescription != null && !initialDescription.trim().isEmpty()) {
            binding.tvPublicationDetailDescription.setText(initialDescription.trim());
            binding.tvPublicationDetailDescription.setTextColor(
                    ContextCompat.getColor(requireContext(), R.color.black));
        } else {
            binding.tvPublicationDetailDescription.setText(R.string.publication_description_empty);
            binding.tvPublicationDetailDescription.setTextColor(
                    ContextCompat.getColor(requireContext(), R.color.secondary_text));
        }

        binding.publicationTabs.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) {
                return;
            }
            if (checkedId == R.id.btnPublicationDescription) {
                showPublicationTab(0);
            } else if (checkedId == R.id.btnPublicationRoute) {
                showPublicationTab(1);
            } else if (checkedId == R.id.btnPublicationEvents) {
                showPublicationTab(2);
            }
        });

        binding.publicationTabs.check(R.id.btnPublicationDescription);
        showPublicationTab(0);

        loadTravelData();
    }
    private void showPublicationTab(int tab) {
        binding.pagePublicationDescription.setVisibility(tab == 0 ? View.VISIBLE : View.GONE);
        binding.pagePublicationRoute.setVisibility(tab == 1 ? View.VISIBLE : View.GONE);
        binding.pagePublicationEvents.setVisibility(tab == 2 ? View.VISIBLE : View.GONE);
    }

    private void setToolbarTitle(String title) {
        if (getActivity() == null) {
            return;
        }
        TextView toolbarTitle = getActivity().findViewById(R.id.tvToolbarTitle);
        if (toolbarTitle != null) {
            toolbarTitle.setText(title);
        }
    }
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
                        String loadedTitle = travel.getTitle().trim();
                        binding.tvPublicationDetailTitle.setText(loadedTitle);
                        setToolbarTitle(loadedTitle);
                    }
                    String dates = TripDetailRenderer.formatDates(
                            travel.getStartDate(), travel.getEndDate());
                    if (!dates.isEmpty()) {
                        binding.tvPublicationDetailDates.setText(dates);
                        binding.tvPublicationDetailDates.setVisibility(View.VISIBLE);
                    }
                    if (travel.getDurationDays() > 0) {
                        binding.tvPublicationDetailDuration.setText(
                                getString(R.string.publication_detail_duration, travel.getDurationDays()));
                        binding.tvPublicationDetailDuration.setVisibility(View.VISIBLE);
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