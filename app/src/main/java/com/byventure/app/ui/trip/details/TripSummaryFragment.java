package com.byventure.app.ui.trip.details;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.byventure.app.databinding.FragmentTripSummaryBinding;

import java.util.Collections;
import java.util.List;

/** Вкладка «Маршрут»: хронологический таймлайн событий и билетов по датам. */
public class TripSummaryFragment extends Fragment {

    private FragmentTripSummaryBinding binding;
    private TripDetailViewModel viewModel;
    private TripRouteAdapter adapter;
    private long travelId = -1L;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentTripSummaryBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        travelId = requireArguments().getLong(TripDetailFragment.ARG_TRAVEL_ID, -1L);
        viewModel = new ViewModelProvider(requireParentFragment()).get(TripDetailViewModel.class);

        adapter = new TripRouteAdapter();
        binding.rvSummary.setAdapter(adapter);

        viewModel.getRouteRowsState().observe(getViewLifecycleOwner(), state -> {
            if (state == null || state.status == SectionState.Status.LOADING) {
                adapter.submitList(Collections.emptyList());
                binding.rvSummary.setVisibility(View.GONE);
                binding.stateView.showLoading();
            } else if (state.status == SectionState.Status.ERROR) {
                adapter.submitList(Collections.emptyList());
                binding.rvSummary.setVisibility(View.GONE);
                binding.stateView.showError(
                        TripDetailFormat.errorMessage(requireContext(), state.error),
                        v -> viewModel.retry(travelId));
            } else {
                List<TripDetailModels.RouteRow> rows = state.data;
                if (rows == null || rows.isEmpty()) {
                    adapter.submitList(Collections.emptyList());
                    binding.rvSummary.setVisibility(View.GONE);
                    binding.stateView.showEmpty();
                } else {
                    binding.stateView.hide();
                    binding.rvSummary.setVisibility(View.VISIBLE);
                    adapter.submitList(rows);
                }
            }
        });

        viewModel.load(travelId);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding.rvSummary.setAdapter(null);
        binding = null;
    }
}
