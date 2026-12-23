package com.byventure.app.ui.profile;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.StaggeredGridLayoutManager;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.byventure.app.R;
import com.byventure.app.data.remote.ApiCallback;
import com.byventure.app.data.remote.ApiClient;
import com.byventure.app.data.remote.ApiError;
import com.byventure.app.data.remote.SessionManager;
import com.byventure.app.data.remote.dto.response.PublicationResponse;
import com.byventure.app.data.remote.dto.response.TravelListItemResponse;
import com.byventure.app.data.remote.dto.response.UserResponse;
import com.byventure.app.data.repository.ArchiveRepository;
import com.byventure.app.data.repository.FavouritesRepository;
import com.byventure.app.data.repository.FeedRepository;
import com.byventure.app.ui.common.RemoteImageLoader;
import com.byventure.app.ui.feed.FeedAdapter;
import com.byventure.app.ui.feed.FeedItems;
import com.byventure.app.ui.publication.PublicationExtras;
import com.google.android.material.button.MaterialButtonToggleGroup;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class ProfileFragment extends Fragment {

    public static final String REQUEST_PUBLICATIONS_REFRESH = "profile_publications_refresh";

    private ProfileViewModel viewModel;
    private MaterialButtonToggleGroup profileTabs;

    private View pagePublications;
    private View pageArchive;
    private View pageFavourites;

    private ImageView ivAvatar;
    private TextView tvUsername;
    private TextView tvPublicationCount;

    private FeedRepository feedRepository;
    private ProfilePublicationAdapter publicationsAdapter;
    private RecyclerView rvPublications;
    private View publicationsStateContainer;
    private ProgressBar progressPublications;
    private TextView tvPublicationsState;
    private final List<PublicationResponse> ownPublications = new ArrayList<>();
    private boolean publicationsLoading = false;

    private ArchiveRepository archiveRepository;
    private LinearLayout archivedTripsContainer;
    private TextView tvArchiveEmpty;

    private FavouritesRepository favouritesRepository;
    private FeedAdapter favouritesAdapter;
    private RecyclerView rvFavourites;
    private SwipeRefreshLayout swipeRefreshFavourites;
    private View favouritesStateContainer;
    private ProgressBar progressFavourites;
    private TextView tvFavouritesState;
    private final List<PublicationResponse> favouritePublications = new ArrayList<>();
    private boolean favouritesLoading = false;


    private final DateTimeFormatter dateFormatter =
            DateTimeFormatter.ofPattern("d MMMM yyyy", new Locale("ru"));


    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        return inflater.inflate(
                R.layout.fragment_profile,
                container,
                false
        );
    }

    @Override
    public void onViewCreated(
            @NonNull View view,
            @Nullable Bundle savedInstanceState
    ) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(this)
                .get(ProfileViewModel.class);

        archiveRepository = new ArchiveRepository(requireContext());
        feedRepository = new FeedRepository(requireContext());

        profileTabs = view.findViewById(R.id.profileTabs);

        pagePublications = view.findViewById(R.id.pagePublications);
        pageArchive = view.findViewById(R.id.pageArchive);
        pageFavourites = view.findViewById(R.id.pageFavourites);

        ivAvatar = view.findViewById(R.id.ivAvatar);
        tvUsername = view.findViewById(R.id.tvUsername);
        tvPublicationCount = view.findViewById(R.id.tvPublicationCount);

        archivedTripsContainer = pageArchive.findViewById(R.id.archivedTripsContainer);
        tvArchiveEmpty = pageArchive.findViewById(R.id.tvArchiveEmpty);

        setupProfileHeader();
        setupPublications();
        setupFavourites();

        getParentFragmentManager().setFragmentResultListener(
                REQUEST_PUBLICATIONS_REFRESH,
                getViewLifecycleOwner(),
                (requestKey, result) -> {
                    viewModel.selectTab(ProfileViewModel.TAB_PUBLICATIONS);
                    loadPublications();
                }
        );

        profileTabs.addOnButtonCheckedListener(
                (group, checkedId, isChecked) -> {
                    if (!isChecked) {
                        return;
                    }

                    if (checkedId == R.id.btnPublications) {
                        viewModel.selectTab(ProfileViewModel.TAB_PUBLICATIONS);
                    } else if (checkedId == R.id.btnArchive) {
                        viewModel.selectTab(ProfileViewModel.TAB_ARCHIVE);
                    } else if (checkedId == R.id.btnFavourites) {
                        viewModel.selectTab(ProfileViewModel.TAB_FAVOURITES);
                    }
                }
        );

        viewModel.getSelectedTab().observe(
                getViewLifecycleOwner(),
                this::showSelectedTab
        );
    }

    @Override
    public void onResume() {
        super.onResume();
        setupProfileHeader();
        int tab = viewModel.getSelectedTab().getValue();
        if (tab == ProfileViewModel.TAB_PUBLICATIONS) {
            loadPublications();
        } else if (tab == ProfileViewModel.TAB_FAVOURITES) {
            loadFavourites();
        }
    }

    private void setupProfileHeader() {
        SessionManager sessionManager = ApiClient.get(requireContext()).sessionManager();
        UserResponse user = sessionManager.getUser();
        RemoteImageLoader.bind(ivAvatar, user.getAvatarUrl());
        tvUsername.setText(user.getDisplayName());
        tvPublicationCount.setText("0");
    }

    private void setupPublications() {
        rvPublications = pagePublications.findViewById(R.id.rvPublications);

        publicationsStateContainer = pagePublications.findViewById(R.id.publicationsStateContainer);
        progressPublications = pagePublications.findViewById(R.id.progressPublications);
        tvPublicationsState = pagePublications.findViewById(R.id.tvPublicationsState);

        rvPublications.setLayoutManager(new StaggeredGridLayoutManager(
                2, StaggeredGridLayoutManager.VERTICAL));

        publicationsAdapter = new ProfilePublicationAdapter(
                this::openPublicationDetails,
                this::deletePublication
        );
        rvPublications.setAdapter(publicationsAdapter);


        renderPublicationsState();
    }

    private void loadPublications() {
        publicationsLoading = true;
        renderPublicationsState();
        Long userId = currentUserId();

        feedRepository.loadUserPublications(userId,
                new ApiCallback<List<PublicationResponse>>() {
                    @Override
                    public void onSuccess(List<PublicationResponse> publications) {
                        publicationsLoading = false;
                        ownPublications.clear();
                        ownPublications.addAll(publications);
                        renderPublications();
                    }

                    @Override
                    public void onError(ApiError error) {
                        publicationsLoading = false;
                        renderPublicationsState();
                    }
                }
        );
    }

    private void renderPublications() {
        publicationsAdapter.setItems(ownPublications);
        tvPublicationCount.setText(String.valueOf(ownPublications.size()));
        renderPublicationsState();
    }

    private void renderPublicationsState() {
        boolean empty = ownPublications.isEmpty();
        publicationsStateContainer.setVisibility(empty ? View.VISIBLE : View.GONE);
        if (empty) {
            progressPublications.setVisibility(publicationsLoading ? View.VISIBLE : View.GONE);
            tvPublicationsState.setText(publicationsLoading
                    ? R.string.publications_loading
                    : R.string.publications_empty);
        }
    }

    private void openPublicationDetails(PublicationResponse publication) {
        Bundle args = new Bundle();
        args.putLong(PublicationExtras.ARG_TRAVEL_ID, publication.getTravelId());
        args.putLong(PublicationExtras.ARG_PUBLICATION_ID, publication.getId());
        args.putString(PublicationExtras.ARG_TITLE, publication.getTitle());
        args.putString(PublicationExtras.ARG_DESCRIPTION, publication.getDescription());
        args.putString(PublicationExtras.ARG_PHOTO_URL, FeedItems.resolvePhotoUrl(publication));
        NavHostFragment.findNavController(ProfileFragment.this)
                .navigate(R.id.action_profileFragment_to_publicationDetailFragment, args);
    }

    private void deletePublication(PublicationResponse publication) {
        long publicationId = publication.getId();
        feedRepository.deletePublication(publicationId, new ApiCallback<Void>() {
            @Override
            public void onSuccess(Void data) {
                favouritesRepository.removePublicationId(publicationId);
                ownPublications.remove(publication);
                renderPublications();
                Toast.makeText(requireContext(), R.string.publications_deleted,
                        Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onError(ApiError error) {
                Toast.makeText(requireContext(), R.string.publications_delete_error,
                        Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void setupFavourites() {
        favouritesRepository = FavouritesRepository.get(requireContext());

        rvFavourites = pageFavourites.findViewById(R.id.rvFavourites);
        swipeRefreshFavourites = pageFavourites.findViewById(R.id.swipeRefreshFavourites);
        favouritesStateContainer = pageFavourites.findViewById(R.id.favouritesStateContainer);
        progressFavourites = pageFavourites.findViewById(R.id.progressFavourites);
        tvFavouritesState = pageFavourites.findViewById(R.id.tvFavouritesState);

        rvFavourites.setLayoutManager(new StaggeredGridLayoutManager(
                2, StaggeredGridLayoutManager.VERTICAL));

        favouritesAdapter = new FeedAdapter(
                Collections.emptyList(),
                this::openFavouriteDetails,
                this::removeFavourite
        );
        rvFavourites.setAdapter(favouritesAdapter);

        swipeRefreshFavourites.setColorSchemeResources(R.color.main);
        swipeRefreshFavourites.setOnRefreshListener(this::loadFavourites);

        favouritesRepository.getFavouriteIds().observe(
                getViewLifecycleOwner(),
                this::renderFavourites
        );
    }

    private Long currentUserId() {
        SessionManager sessionManager =
                ApiClient.get(requireContext()).sessionManager();
        UserResponse user = sessionManager.getUser();
        return user.getId();
    }

    private void loadFavourites() {
        favouritesLoading = true;
        renderFavourites(favouritesRepository.currentIds());

        favouritesRepository.loadFavouritePublications(
                currentUserId(),
                new ApiCallback<List<PublicationResponse>>() {
                    @Override
                    public void onSuccess(List<PublicationResponse> publications) {
                        favouritesLoading = false;
                        swipeRefreshFavourites.setRefreshing(false);
                        favouritePublications.clear();
                        favouritePublications.addAll(publications);
                        renderFavourites(favouritesRepository.currentIds());
                    }

                    @Override
                    public void onError(ApiError error) {
                        favouritesLoading = false;
                        swipeRefreshFavourites.setRefreshing(false);
                        renderFavourites(favouritesRepository.currentIds());
                    }
                }
        );
    }

    private void renderFavourites(Set<Long> favouriteIds) {
        List<FeedAdapter.TravelItem> items = new ArrayList<>();
        for (PublicationResponse publication : favouritePublications) {
            if (favouriteIds.contains(publication.getId())) {
                items.add(FeedItems.fromPublication(publication));
            }
        }

        favouritesAdapter.setItems(items);
        favouritesAdapter.setFavouriteIds(favouriteIds);
        renderFavouritesState(items.isEmpty());
    }

    private void renderFavouritesState(boolean listEmpty) {
        favouritesStateContainer.setVisibility(listEmpty ? View.VISIBLE : View.GONE);
        if (listEmpty) {
            progressFavourites.setVisibility(favouritesLoading ? View.VISIBLE : View.GONE);
            tvFavouritesState.setText(favouritesLoading
                    ? R.string.favourites_loading
                    : R.string.favourites_empty);
        }
    }

    private void openFavouriteDetails(FeedAdapter.TravelItem travel) {
        Bundle args = new Bundle();
        args.putLong(PublicationExtras.ARG_TRAVEL_ID, travel.getTravelId());
        args.putLong(PublicationExtras.ARG_PUBLICATION_ID, travel.getPublicationId());
        args.putString(PublicationExtras.ARG_TITLE, travel.getTitle());
        args.putString(PublicationExtras.ARG_DESCRIPTION, travel.getDescription());
        args.putString(PublicationExtras.ARG_PHOTO_URL, travel.getCoverPhotoUrl());
        NavHostFragment.findNavController(ProfileFragment.this)
                .navigate(R.id.action_profileFragment_to_publicationDetailFragment, args);
    }

    private void removeFavourite(FeedAdapter.TravelItem travel) {
        favouritesRepository.toggleFavourite(travel.getPublicationId(),
                new ApiCallback<Boolean>() {
                    @Override
                    public void onSuccess(Boolean data) {
                    }

                    @Override
                    public void onError(ApiError error) {
                    }
                });
    }

    private void showSelectedTab(Integer tab) {
        pagePublications.setVisibility(View.GONE);
        pageArchive.setVisibility(View.GONE);
        pageFavourites.setVisibility(View.GONE);

        switch (tab) {
            case ProfileViewModel.TAB_PUBLICATIONS:
                pagePublications.setVisibility(View.VISIBLE);
                profileTabs.check(R.id.btnPublications);
                loadPublications();
                break;

            case ProfileViewModel.TAB_ARCHIVE:
                pageArchive.setVisibility(View.VISIBLE);
                profileTabs.check(R.id.btnArchive);
                loadArchivedTrips();
                break;

            case ProfileViewModel.TAB_FAVOURITES:
                pageFavourites.setVisibility(View.VISIBLE);
                profileTabs.check(R.id.btnFavourites);
                loadFavourites();
                break;
        }
    }

    private void loadArchivedTrips() {
        tvArchiveEmpty.setVisibility(View.VISIBLE);
        tvArchiveEmpty.setText(R.string.archive_loading);
        archivedTripsContainer.removeAllViews();

        archiveRepository.loadArchivedTravels(
                currentUserId(),
                new ApiCallback<List<TravelListItemResponse>>() {
                    @Override
                    public void onSuccess(List<TravelListItemResponse> travels) {
                        displayArchivedTrips(travels);
                    }

                    @Override
                    public void onError(ApiError error) {
                        tvArchiveEmpty.setText(R.string.archive_error);
                    }
                }
        );
    }

    private void displayArchivedTrips(List<TravelListItemResponse> travels) {
        archivedTripsContainer.removeAllViews();

        if (travels.isEmpty()) {
            tvArchiveEmpty.setVisibility(View.VISIBLE);
            return;
        }

        tvArchiveEmpty.setVisibility(View.GONE);
        LayoutInflater inflater = LayoutInflater.from(requireContext());

        for (final TravelListItemResponse travel : travels) {
            View item = inflater.inflate(
                    R.layout.item_profile_trip,
                    archivedTripsContainer,
                    false
            );

            TextView tvTitle = item.findViewById(R.id.tvTripTitle);
            TextView tvDates = item.findViewById(R.id.tvTripDates);
            TextView tvDuration = item.findViewById(R.id.tvTripDuration);
            TextView tvVisited = item.findViewById(R.id.tvVisitedPlaces);

            final String tripTitle = travel.getTitle();
            tvTitle.setText(tripTitle);

            final long travelId = travel.getId();
            item.setOnClickListener(v -> {
                Bundle args = new Bundle();
                args.putLong(PublicationExtras.ARG_TRAVEL_ID, travelId);
                args.putString(PublicationExtras.ARG_TITLE, tripTitle);
                NavHostFragment.findNavController(ProfileFragment.this)
                        .navigate(R.id.action_profileFragment_to_archiveTripDetailFragment, args);
            });

            String dates = travel.getStartDate().format(dateFormatter)
                    + " — "
                    + travel.getEndDate().format(dateFormatter);
            tvDates.setText(dates);
            tvDuration.setText(String.valueOf(travel.getDurationDays()));

            if (tvVisited.getParent() instanceof View) {
                ((View) tvVisited.getParent()).setVisibility(View.GONE);
            }

            archivedTripsContainer.addView(item);
        }
    }
}
