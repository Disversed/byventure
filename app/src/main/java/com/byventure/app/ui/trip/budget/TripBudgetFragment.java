package com.byventure.app.ui.trip.budget;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.byventure.app.R;
import com.byventure.app.data.remote.dto.response.BudgetCategoryBreakdownResponse;
import com.byventure.app.data.remote.dto.response.TravelResponse;
import com.byventure.app.databinding.FragmentTripBudgetBinding;
import com.byventure.app.ui.trip.details.SectionState;
import com.byventure.app.ui.trip.details.TripDetailFormat;
import com.byventure.app.ui.trip.details.TripDetailFragment;
import com.byventure.app.ui.trip.details.TripDetailViewModel;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Вкладка «Бюджет» архивной поездки: только реальные данные с сервера. */
public class TripBudgetFragment extends Fragment {

    private FragmentTripBudgetBinding binding;
    private TripDetailViewModel viewModel;
    private BudgetCategoryAdapter adapter;
    private long travelId = -1L;

    public static TripBudgetFragment newInstance() {
        return new TripBudgetFragment();
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentTripBudgetBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        travelId = requireArguments().getLong(TripDetailFragment.ARG_TRAVEL_ID, -1L);
        viewModel = new ViewModelProvider(requireParentFragment()).get(TripDetailViewModel.class);

        adapter = new BudgetCategoryAdapter();
        binding.rvBudgetCategories.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvBudgetCategories.setAdapter(adapter);

        viewModel.getTravelState().observe(getViewLifecycleOwner(), this::render);
        viewModel.load(travelId);
    }

    private void render(@Nullable SectionState<TravelResponse> state) {
        if (binding == null) return;

        if (state == null || state.status == SectionState.Status.LOADING) {
            binding.contentScroll.setVisibility(View.GONE);
            adapter.submitList(Collections.emptyList());
            binding.stateView.showLoading();
            return;
        }

        if (state.status == SectionState.Status.ERROR) {
            binding.contentScroll.setVisibility(View.GONE);
            adapter.submitList(Collections.emptyList());
            binding.stateView.showError(
                    TripDetailFormat.errorMessage(requireContext(), state.error),
                    v -> viewModel.retry(travelId));
            return;
        }

        TravelResponse travel = state.data;
        TravelResponse.BudgetSummary budget = travel == null ? null : travel.getBudget();
        if (budget == null) {
            binding.contentScroll.setVisibility(View.GONE);
            adapter.submitList(Collections.emptyList());
            binding.stateView.showEmpty();
            return;
        }

        binding.stateView.hide();
        binding.contentScroll.setVisibility(View.VISIBLE);

        String currency = budget.getCurrency();
        BigDecimal spent = budget.getSpentAmount() == null
                ? BigDecimal.ZERO : budget.getSpentAmount();
        binding.tvBudgetSpent.setText(TripDetailFormat.formatAmount(spent, currency));

        if (budget.getTotalAmount() != null) {
            binding.tvBudgetTotal.setText(getString(
                    R.string.trip_detail_budget_total,
                    TripDetailFormat.formatAmount(budget.getTotalAmount(), currency)));
            binding.tvBudgetTotal.setVisibility(View.VISIBLE);
        } else {
            binding.tvBudgetTotal.setVisibility(View.GONE);
        }

        List<BudgetCategoryItem> items = new ArrayList<>();
        List<BudgetDonutView.Slice> slices = new ArrayList<>();
        List<BudgetCategoryBreakdownResponse> categories = budget.getCategories();
        if (categories != null) {
            for (BudgetCategoryBreakdownResponse category : categories) {
                if (category == null) continue;
                BigDecimal amount = category.getSpentAmount() == null
                        ? BigDecimal.ZERO : category.getSpentAmount();
                items.add(new BudgetCategoryItem(
                        category.getName(),
                        category.getCode(),
                        category.getIconKey(),
                        amount,
                        currency));
                if (amount.signum() > 0) {
                    int color = ContextCompat.getColor(requireContext(),
                            BudgetVisuals.colorRes(category.getCode(), category.getIconKey()));
                    slices.add(new BudgetDonutView.Slice(amount.floatValue(), color));
                }
            }
        }

        binding.donutChart.setSlices(slices);
        adapter.submitList(items);

        if (items.isEmpty()) {
            binding.rvBudgetCategories.setVisibility(View.GONE);
            binding.tvCategoriesEmpty.setVisibility(View.VISIBLE);
        } else {
            binding.rvBudgetCategories.setVisibility(View.VISIBLE);
            binding.tvCategoriesEmpty.setVisibility(View.GONE);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding.rvBudgetCategories.setAdapter(null);
        binding = null;
    }
}
