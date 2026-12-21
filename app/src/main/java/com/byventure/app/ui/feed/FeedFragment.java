package com.byventure.app.ui.feed;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.StaggeredGridLayoutManager;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.byventure.app.R;
import com.byventure.app.data.remote.ApiCallback;
import com.byventure.app.data.remote.ApiError;
import com.byventure.app.ui.trip.details.TripDetailFragment;
import com.google.android.material.button.MaterialButton;

import java.util.List;

public class FeedFragment extends Fragment {

    private FeedViewModel viewModel;
    private FeedAdapter adapter;

    private SwipeRefreshLayout swipeRefreshFeed;
    private RecyclerView recyclerView;
    private View feedStateContainer;
    private ProgressBar feedProgress;
    private TextView tvFeedState;
    private MaterialButton btnFeedRetry;

    public static FeedFragment newInstance() {
        return new FeedFragment();
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        return inflater.inflate(
                R.layout.fragment_feed,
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
                .get(FeedViewModel.class);

        swipeRefreshFeed = view.findViewById(R.id.swipeRefreshFeed);
        recyclerView = view.findViewById(R.id.rvTravels);
        feedStateContainer = view.findViewById(R.id.feedStateContainer);
        feedProgress = view.findViewById(R.id.feedProgress);
        tvFeedState = view.findViewById(R.id.tvFeedState);
        btnFeedRetry = view.findViewById(R.id.btnFeedRetry);

        setupFeed();

        swipeRefreshFeed.setColorSchemeResources(R.color.main);
        swipeRefreshFeed.setOnRefreshListener(() -> {
            if (viewModel.isLoading()) {
                swipeRefreshFeed.setRefreshing(false);
                return;
            }
            viewModel.loadFeed(true);
            viewModel.refreshFavourites();
        });

        btnFeedRetry.setOnClickListener(v -> viewModel.loadFeed(true));

        viewModel.getItems().observe(getViewLifecycleOwner(), items -> {
            adapter.setItems(items);
            renderState();
        });

        viewModel.getLoading().observe(getViewLifecycleOwner(), loading -> {
            if (!Boolean.TRUE.equals(loading)) {
                swipeRefreshFeed.setRefreshing(false);
            }
            renderState();
        });

        viewModel.getError().observe(getViewLifecycleOwner(), message -> {
            if (message != null && hasItems() && isAdded() && getView() != null) {
                Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
                viewModel.clearError();
                return;
            }
            renderState();
        });

        viewModel.getFavouriteIds().observe(getViewLifecycleOwner(), ids ->
                adapter.setFavouriteIds(ids)
        );

        viewModel.loadFeed(false);
    }

    @Override
    public void onResume() {
        super.onResume();
        if (viewModel != null) {
            viewModel.loadFeed(true);
            viewModel.refreshFavourites();
        }
    }

    // Настройка списка путешествий
    private void setupFeed() {
        // Сетка в две колонки
        StaggeredGridLayoutManager layoutManager =
                new StaggeredGridLayoutManager(
                        2,
                        StaggeredGridLayoutManager.VERTICAL
                );

        recyclerView.setLayoutManager(layoutManager);

        adapter = new FeedAdapter(
                null,
                this::openTravelDetails,
                this::toggleFavourite
        );

        recyclerView.setAdapter(adapter);
    }

    private boolean hasItems() {
        List<FeedAdapter.TravelItem> items = viewModel.getItems().getValue();
        return items != null && !items.isEmpty();
    }

    private void renderState() {
        if (feedStateContainer == null || !isAdded() || getView() == null) {
            return;
        }

        boolean hasItems = hasItems();
        boolean loading = Boolean.TRUE.equals(viewModel.getLoading().getValue());
        String error = viewModel.getError().getValue();

        if (hasItems) {
            feedStateContainer.setVisibility(View.GONE);
            swipeRefreshFeed.setVisibility(View.VISIBLE);
            return;
        }

        feedStateContainer.setVisibility(View.VISIBLE);

        if (loading || !viewModel.isFeedLoaded()) {
            feedProgress.setVisibility(View.VISIBLE);
            tvFeedState.setTextColor(ContextCompat.getColor(
                    requireContext(), R.color.secondary_text));
            tvFeedState.setText(R.string.feed_loading);
            btnFeedRetry.setVisibility(View.GONE);
        } else if (error != null) {
            feedProgress.setVisibility(View.GONE);
            tvFeedState.setTextColor(ContextCompat.getColor(
                    requireContext(), R.color.error));
            tvFeedState.setText(error);
            btnFeedRetry.setVisibility(View.VISIBLE);
        } else {
            feedProgress.setVisibility(View.GONE);
            tvFeedState.setTextColor(ContextCompat.getColor(
                    requireContext(), R.color.secondary_text));
            tvFeedState.setText(R.string.feed_empty);
            btnFeedRetry.setVisibility(View.GONE);
        }
    }

    private void openTravelDetails(FeedAdapter.TravelItem travel) {
        if (travel == null || travel.getTravelId() <= 0L) {
            return;
        }
        Bundle args = new Bundle();
        args.putLong(TripDetailFragment.ARG_TRAVEL_ID, travel.getTravelId());
        args.putLong(TripDetailFragment.ARG_PUBLICATION_ID, travel.getPublicationId());
        args.putString(TripDetailFragment.ARG_TITLE, travel.getTitle());
        args.putString(TripDetailFragment.ARG_DESCRIPTION, travel.getDescription());
        NavHostFragment.findNavController(this)
                .navigate(R.id.action_feedFragment_to_tripDetailFragment, args);
    }

    private void toggleFavourite(FeedAdapter.TravelItem travel) {
        if (travel == null) {
            return;
        }
        viewModel.toggleFavourite(travel.getPublicationId(), new ApiCallback<Boolean>() {
            @Override
            public void onSuccess(Boolean data) {
            }

            @Override
            public void onError(ApiError error) {
                if (!isAdded() || getView() == null) {
                    return;
                }
                String message = FeedItems.errorMessage(
                        requireContext(),
                        error,
                        getString(R.string.feed_favourite_error)
                );
                Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
            }
        });
    }
}
