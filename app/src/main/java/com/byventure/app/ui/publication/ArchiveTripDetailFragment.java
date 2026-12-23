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
import androidx.navigation.fragment.NavHostFragment;

import com.byventure.app.R;
import com.byventure.app.data.remote.ApiCallback;
import com.byventure.app.data.remote.ApiError;
import com.byventure.app.data.remote.dto.response.EventResponse;
import com.byventure.app.data.remote.dto.response.TicketResponse;
import com.byventure.app.data.remote.dto.response.TravelResponse;
import com.byventure.app.data.repository.TripRepository;
import com.byventure.app.databinding.FragmentArchiveTripDetailBinding;
import com.byventure.app.ui.common.RemoteImageLoader;

import java.util.List;

public class ArchiveTripDetailFragment extends Fragment {

    private FragmentArchiveTripDetailBinding binding;
    private TripRepository tripRepository;

    private long travelId = -1L;
    @Nullable
    private String currentTitle;
    @Nullable
    private String initialDescription;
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
        initialDescription = args == null ? null : args.getString(PublicationExtras.ARG_DESCRIPTION);
        String photoUrl = args == null ? null : args.getString(PublicationExtras.ARG_PHOTO_URL);

        tripRepository = new TripRepository(requireContext());

        String title = TripDetailRenderer.textOr(currentTitle, getString(R.string.profile_trip_fallback));
        binding.tvArchiveDetailTitle.setText(title);
        setToolbarTitle(title);

        if (initialDescription != null && !initialDescription.trim().isEmpty()) {
            binding.tvArchiveDetailDescription.setText(initialDescription.trim());
            binding.tvArchiveDetailDescription.setTextColor(
                    ContextCompat.getColor(requireContext(), R.color.black));
        } else {
            binding.tvArchiveDetailDescription.setText(R.string.publication_description_empty);
            binding.tvArchiveDetailDescription.setTextColor(
                    ContextCompat.getColor(requireContext(), R.color.secondary_text));
        }

        binding.archiveTabs.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (!isChecked) {
                return;
            }
            if (checkedId == R.id.btnArchiveDescription) {
                showArchiveTab(0);
            } else if (checkedId == R.id.btnArchiveRoute) {
                showArchiveTab(1);
            } else if (checkedId == R.id.btnArchiveEvents) {
                showArchiveTab(2);
            }
        });

        binding.archiveTabs.check(R.id.btnArchiveDescription);
        showArchiveTab(0);

        binding.btnArchivePublish.setOnClickListener(v -> openPublishScreen());
        loadTravelData();
    }

    private void showArchiveTab(int tab) {
        binding.pageArchiveDescription.setVisibility(tab == 0 ? View.VISIBLE : View.GONE);
        binding.pageArchiveRoute.setVisibility(tab == 1 ? View.VISIBLE : View.GONE);
        binding.pageArchiveEvents.setVisibility(tab == 2 ? View.VISIBLE : View.GONE);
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
                    setToolbarTitle(currentTitle);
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