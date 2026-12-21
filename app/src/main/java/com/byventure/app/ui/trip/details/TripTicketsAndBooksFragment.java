package com.byventure.app.ui.trip.details;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.byventure.app.databinding.FragmentTripTicketsAndBooksBinding;

import java.util.Collections;
import java.util.List;

/** Вкладка «Билеты» архивной поездки: только просмотр, без добавления и редактирования. */
public class TripTicketsAndBooksFragment extends Fragment {

    private FragmentTripTicketsAndBooksBinding binding;
    private TripDetailViewModel viewModel;
    private TripDetailTicketsAdapter adapter;
    private long travelId = -1L;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentTripTicketsAndBooksBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        travelId = requireArguments().getLong(TripDetailFragment.ARG_TRAVEL_ID, -1L);
        viewModel = new ViewModelProvider(requireParentFragment()).get(TripDetailViewModel.class);

        adapter = new TripDetailTicketsAdapter();
        binding.rvEntries.setAdapter(adapter);

        viewModel.getTicketRowsState().observe(getViewLifecycleOwner(), state -> {
            if (state == null || state.status == SectionState.Status.LOADING) {
                adapter.submitList(Collections.emptyList());
                binding.rvEntries.setVisibility(View.GONE);
                binding.stateView.showLoading();
            } else if (state.status == SectionState.Status.ERROR) {
                adapter.submitList(Collections.emptyList());
                binding.rvEntries.setVisibility(View.GONE);
                binding.stateView.showError(
                        TripDetailFormat.errorMessage(requireContext(), state.error),
                        v -> viewModel.retry(travelId));
            } else {
                List<TripDetailModels.TicketRow> rows = state.data;
                if (rows == null || rows.isEmpty()) {
                    adapter.submitList(Collections.emptyList());
                    binding.rvEntries.setVisibility(View.GONE);
                    binding.stateView.showEmpty();
                } else {
                    binding.stateView.hide();
                    binding.rvEntries.setVisibility(View.VISIBLE);
                    adapter.submitList(rows);
                }
            }
        });

        viewModel.load(travelId);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding.rvEntries.setAdapter(null);
        binding = null;
    }
}
