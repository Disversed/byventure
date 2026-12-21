package com.byventure.app.ui.trip.details;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;
import androidx.viewpager2.widget.ViewPager2;

import com.byventure.app.R;
import com.byventure.app.data.remote.ApiCallback;
import com.byventure.app.data.remote.ApiClient;
import com.byventure.app.data.remote.ApiError;
import com.byventure.app.data.remote.SessionManager;
import com.byventure.app.data.remote.dto.response.TravelResponse;
import com.byventure.app.data.remote.dto.response.UserResponse;
import com.byventure.app.data.repository.FavouritesRepository;
import com.byventure.app.databinding.FragmentTripDetailBinding;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;

import java.util.Set;

/**
 * Экран поездки: в архивном режиме — 4 вкладки с бюджетом и кнопкой «Опубликовать»,
 * в режиме публикации из ленты — Описание/Маршрут/События/Билеты, закладка и «В предстоящие».
 */
public class TripDetailFragment extends Fragment {

    public static final String ARG_TRAVEL_ID = "travelId";
    public static final String ARG_TITLE = "title";
    public static final String ARG_DESCRIPTION = "description";
    public static final String ARG_PUBLICATION_ID = "publicationId";

    private FragmentTripDetailBinding binding;
    private TripDetailViewModel viewModel;
    private TabLayoutMediator tabMediator;
    private ViewPager2.OnPageChangeCallback pageChangeCallback;
    private long travelId = -1L;
    private long publicationId = -1L;
    private boolean publicationMode = false;
    @Nullable
    private String publicationTitle;
    @Nullable
    private String currentTravelTitle;
    @Nullable
    private String publicationDescription;
    @Nullable
    private FavouritesRepository favouritesRepository;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentTripDetailBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        Bundle args = getArguments();
        travelId = args == null ? -1L : args.getLong(ARG_TRAVEL_ID, -1L);
        publicationId = args == null ? -1L : args.getLong(ARG_PUBLICATION_ID, -1L);
        publicationMode = publicationId > 0L;
        publicationTitle = args == null ? null : args.getString(ARG_TITLE);
        currentTravelTitle = publicationTitle;
        publicationDescription = args == null ? null : args.getString(ARG_DESCRIPTION);

        if (publicationMode) {
            binding.header.setVisibility(View.GONE);
            binding.publicationHeader.setVisibility(View.VISIBLE);
            binding.tvPublicationTitle.setText(TripDetailFormat.textOr(
                    publicationTitle, getString(R.string.trip_detail_title_fallback)));
            binding.ivPublicationBack.setOnClickListener(v -> navigateBack());
            binding.ivPublicationBookmark.setOnClickListener(v -> toggleFavourite());
            setupFavourite();
        } else {
            binding.header.setVisibility(View.VISIBLE);
            binding.publicationHeader.setVisibility(View.GONE);
            binding.tvTripTitle.setText(TripDetailFormat.textOr(
                    publicationTitle, getString(R.string.trip_detail_title_fallback)));
        }

        binding.ivBack.setOnClickListener(v -> navigateBack());

        if (publicationMode) {
            binding.bottomBar.btnBottomAction.setText(R.string.trip_detail_upcoming);
            binding.bottomBar.btnBottomAction.setOnClickListener(null);
        } else {
            binding.bottomBar.btnBottomAction.setText(R.string.trip_detail_publish);
            binding.bottomBar.btnBottomAction.setOnClickListener(v -> openPublishScreen());
        }

        viewModel = new ViewModelProvider(this).get(TripDetailViewModel.class);
        viewModel.load(travelId);

        viewModel.getTravelState().observe(getViewLifecycleOwner(), state -> {
            if (state != null && state.status == SectionState.Status.SUCCESS
                    && state.data != null) {
                TravelResponse travel = state.data;
                if (TripDetailFormat.hasText(travel.getTitle())) {
                    currentTravelTitle = travel.getTitle().trim();
                }
                if (!TripDetailFormat.hasText(publicationTitle)
                        && TripDetailFormat.hasText(travel.getTitle())) {
                    if (publicationMode) {
                        binding.tvPublicationTitle.setText(travel.getTitle().trim());
                    } else {
                        binding.tvTripTitle.setText(travel.getTitle().trim());
                    }
                } else if (!publicationMode && TripDetailFormat.hasText(travel.getTitle())) {
                    binding.tvTripTitle.setText(travel.getTitle().trim());
                }
            }
        });

        TripPagerAdapter pagerAdapter = publicationMode
                ? new TripPagerAdapter(this, travelId, publicationTitle, publicationDescription)
                : new TripPagerAdapter(this, travelId);
        binding.viewPager.setAdapter(pagerAdapter);

        String[] titles = publicationMode
                ? new String[]{
                        getString(R.string.trip_detail_tab_description),
                        getString(R.string.trip_detail_tab_route),
                        getString(R.string.trip_detail_tab_events),
                        getString(R.string.trip_detail_tab_tickets)
                }
                : new String[]{
                        getString(R.string.trip_detail_tab_route),
                        getString(R.string.trip_detail_tab_budget),
                        getString(R.string.trip_detail_tab_events),
                        getString(R.string.trip_detail_tab_tickets)
                };

        binding.tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                styleTab(tab, true);
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
                styleTab(tab, false);
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
            }
        });

        tabMediator = new TabLayoutMediator(binding.tabLayout, binding.viewPager, (tab, position) -> {
            View custom = LayoutInflater.from(requireContext())
                    .inflate(R.layout.item_trip_tab, binding.tabLayout, false);
            TextView tv = custom.findViewById(R.id.tvTabTitle);
            tv.setText(titles[position]);
            if (publicationMode) {
                int horizontal = Math.round(8 * getResources().getDisplayMetrics().density);
                tv.setPadding(horizontal, 0, horizontal, 0);
            }
            tab.setCustomView(custom);
        });
        tabMediator.attach();

        for (int i = 0; i < binding.tabLayout.getTabCount(); i++) {
            TabLayout.Tab tab = binding.tabLayout.getTabAt(i);
            if (tab != null) {
                styleTab(tab, i == binding.viewPager.getCurrentItem());
            }
        }

        pageChangeCallback = new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                if (binding == null) return;
                TabLayout.Tab tab = binding.tabLayout.getTabAt(position);
                if (tab != null) tab.select();
            }
        };
        binding.viewPager.registerOnPageChangeCallback(pageChangeCallback);
    }

    private void navigateBack() {
        if (getActivity() != null) {
            getActivity().getOnBackPressedDispatcher().onBackPressed();
        }
    }

    private void openPublishScreen() {
        if (publicationMode || travelId <= 0L) {
            return;
        }
        Bundle args = new Bundle();
        args.putLong(ARG_TRAVEL_ID, travelId);
        if (TripDetailFormat.hasText(currentTravelTitle)) {
            args.putString(ARG_TITLE, currentTravelTitle);
        }
        NavHostFragment.findNavController(this)
                .navigate(R.id.action_tripDetailFragment_to_publishTravelFragment, args);
    }

    private void setupFavourite() {
        favouritesRepository = FavouritesRepository.get(requireContext());
        Long userId = currentUserId();
        favouritesRepository.syncUser(userId);
        favouritesRepository.getFavouriteIds().observe(
                getViewLifecycleOwner(),
                this::renderFavourite
        );
        renderFavourite(favouritesRepository.currentIds());
    }

    @Nullable
    private Long currentUserId() {
        SessionManager sessionManager = ApiClient.get(requireContext()).sessionManager();
        UserResponse user = sessionManager.getUser();
        return user == null ? null : user.getId();
    }

    private void renderFavourite(@Nullable Set<Long> favouriteIds) {
        if (binding == null || !publicationMode) {
            return;
        }
        boolean favourite = favouriteIds != null && favouriteIds.contains(publicationId);
        binding.ivPublicationBookmark.setImageResource(
                favourite ? R.drawable.ic_bookmark_feed : R.drawable.ic_bookmark_outline_feed);
        binding.ivPublicationBookmark.setContentDescription(getString(
                favourite ? R.string.feed_favourite_remove : R.string.feed_favourite_add));
    }

    private void toggleFavourite() {
        if (favouritesRepository == null || publicationId <= 0L) {
            return;
        }
        Long userId = currentUserId();
        if (userId == null) {
            Toast.makeText(requireContext(), R.string.favourites_user_error,
                    Toast.LENGTH_SHORT).show();
            return;
        }
        favouritesRepository.toggleFavourite(userId, publicationId,
                new ApiCallback<Boolean>() {
                    @Override
                    public void onSuccess(Boolean data) {
                    }

                    @Override
                    public void onError(ApiError error) {
                        if (!isAdded() || getView() == null) {
                            return;
                        }
                        String message = TripDetailFormat.hasText(error == null ? null : error.getMessage())
                                ? error.getMessage().trim()
                                : getString(R.string.feed_favourite_error);
                        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
                    }
                });
    }

    private void styleTab(@Nullable TabLayout.Tab tab, boolean selected) {
        if (tab == null) return;
        View custom = tab.getCustomView();
        if (custom == null) return;
        custom.setSelected(selected);
        TextView tv = custom.findViewById(R.id.tvTabTitle);
        if (tv != null) {
            tv.setSelected(selected);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (tabMediator != null) {
            tabMediator.detach();
            tabMediator = null;
        }
        if (pageChangeCallback != null) {
            binding.viewPager.unregisterOnPageChangeCallback(pageChangeCallback);
            pageChangeCallback = null;
        }
        binding.viewPager.setAdapter(null);
        binding = null;
    }
}
