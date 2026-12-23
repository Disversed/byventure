package com.byventure.app.ui.feed;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;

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
import com.byventure.app.data.remote.ApiError;
import com.byventure.app.ui.publication.PublicationExtras;

import java.util.Collections;

public class FeedFragment extends Fragment {

    private FeedViewModel viewModel;
    private FeedAdapter adapter;

    private RecyclerView recyclerView;
    private View feedStateContainer;
    private ProgressBar feedProgress;
    private TextView tvFeedState;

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

        recyclerView = view.findViewById(R.id.rvTravels);
        feedStateContainer = view.findViewById(R.id.feedStateContainer);
        feedProgress = view.findViewById(R.id.feedProgress);
        tvFeedState = view.findViewById(R.id.tvFeedState);

        setupFeed();


        viewModel.getItems().observe(getViewLifecycleOwner(), items -> {
            adapter.setItems(items);
            renderState();
        });


        viewModel.getFavouriteIds().observe(getViewLifecycleOwner(), ids ->
                adapter.setFavouriteIds(ids)
        );

        viewModel.loadFeed();
    }

    @Override
    public void onResume() {
        super.onResume();
        viewModel.loadFeed();
        viewModel.refreshFavourites();
    }

    private void setupFeed() {
        StaggeredGridLayoutManager layoutManager =
                new StaggeredGridLayoutManager(
                        2,
                        StaggeredGridLayoutManager.VERTICAL
                );

        recyclerView.setLayoutManager(layoutManager);

        adapter = new FeedAdapter(
                Collections.emptyList(),
                this::openTravelDetails,
                this::toggleFavourite
        );

        recyclerView.setAdapter(adapter);
    }

    private void renderState() {
        boolean hasItems = !viewModel.getItems().getValue().isEmpty();
        if (hasItems) {
            feedStateContainer.setVisibility(View.GONE);
            return;
        }

        feedStateContainer.setVisibility(View.VISIBLE);
        boolean loading = Boolean.TRUE.equals(viewModel.getLoading().getValue());
        feedProgress.setVisibility(loading ? View.VISIBLE : View.GONE);
        tvFeedState.setText(loading ? R.string.feed_loading : R.string.feed_empty);
    }

    private void openTravelDetails(FeedAdapter.TravelItem travel) {
        Bundle args = new Bundle();
        args.putLong(PublicationExtras.ARG_TRAVEL_ID, travel.getTravelId());
        args.putLong(PublicationExtras.ARG_PUBLICATION_ID, travel.getPublicationId());
        args.putString(PublicationExtras.ARG_TITLE, travel.getTitle());
        args.putString(PublicationExtras.ARG_DESCRIPTION, travel.getDescription());
        args.putString(PublicationExtras.ARG_PHOTO_URL, travel.getCoverPhotoUrl());
        NavHostFragment.findNavController(this)
                .navigate(R.id.action_feedFragment_to_publicationDetailFragment, args);
    }

    private void toggleFavourite(FeedAdapter.TravelItem travel) {
        viewModel.toggleFavourite(travel.getPublicationId(), new ApiCallback<Boolean>() {
            @Override
            public void onSuccess(Boolean data) {
            }

            @Override
            public void onError(ApiError error) {
            }
        });
    }
}
