package com.byventure.app.ui.trip.budget;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.byventure.app.R;
import com.byventure.app.databinding.FragmentTripBudgetBinding;
import com.byventure.app.ui.trip.details.dialogs.ChangeBudgetSheetFragment;
import com.byventure.app.ui.trip.model.TripViewModel;
import com.byventure.app.ui.trip.new_trip.common.TripFormats;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;

/**
 * Вкладка "Бюджет" текущего путешествия.
 *
 * Данные берутся из TripViewModel (GET /budget и GET /expenses), а этот экран
 * только показывает их в выбранном режиме "Весь / Сегодня" и открывает
 * попап изменения общей суммы бюджета.
 */
public class TripBudgetFragment extends Fragment {

    private static final String CHANGE_BUDGET_TAG = "ChangeBudgetSheet";

    private FragmentTripBudgetBinding binding;
    private TripBudgetViewModel viewModel;
    private TripViewModel tripViewModel;
    private BudgetCategoryAdapter adapter;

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

        tripViewModel = new ViewModelProvider(requireActivity()).get(TripViewModel.class);
        viewModel = new ViewModelProvider(this).get(TripBudgetViewModel.class);

        setupRecyclerView();
        setupModeSwitcher();
        initObservers();

        binding.bottomBar.btnBottomAction.setText("Настроить бюджет");
        binding.bottomBar.btnBottomAction.setOnClickListener(v -> {
            if (getParentFragmentManager().findFragmentByTag(CHANGE_BUDGET_TAG) != null) return;
            new ChangeBudgetSheetFragment().show(getParentFragmentManager(), CHANGE_BUDGET_TAG);
        });

        tripViewModel.loadCurrentTrip();
    }

    private void setupRecyclerView() {
        adapter = new BudgetCategoryAdapter(this::openCategoryExpenses);
        binding.rvBudgetCategories.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvBudgetCategories.setAdapter(adapter);
    }

    /** Переход к списку трат выбранной категории. */
    private void openCategoryExpenses(TripBudgetViewModel.CategoryExpenseModel item) {
        if (item == null || item.categoryId == null) return;

        String name = item.category != null ? getString(item.category.labelRes) : item.name;
        String code = item.category != null ? item.category.name() : null;
        Bundle args = CategoryExpensesFragment.args(item.categoryId, name, code);

        NavHostFragment.findNavController(requireParentFragment())
                .navigate(R.id.action_tripDetail_to_categoryExpenses, args);
    }

    private void setupModeSwitcher() {
        // Обработка нажатий на сегментированные кнопки («Весь» / «Сегодня»)
        binding.toggleGroupBudget.addOnButtonCheckedListener((group, checkedId, isChecked) -> {
            if (isChecked) {
                if (checkedId == R.id.btnTabAll) {
                    viewModel.setMode(TripBudgetViewModel.BudgetMode.ALL);
                } else if (checkedId == R.id.btnTabToday) {
                    viewModel.setMode(TripBudgetViewModel.BudgetMode.TODAY);
                }
            }
        });
    }

    private void initObservers() {
        // Бюджет и траты приходят из общего TripViewModel текущего путешествия.
        tripViewModel.getBudget().observe(getViewLifecycleOwner(), viewModel::setBudget);
        tripViewModel.getExpenses().observe(getViewLifecycleOwner(), viewModel::setExpenses);

        // Наблюдаем за изменением финансовых показателей
        viewModel.getBudgetSummary().observe(getViewLifecycleOwner(), summary -> {
            if (summary != null) {
                updateBudgetUI(summary.planned, summary.spent, summary.remaining);
            } else {
                binding.tvBudgetPlanned.setText(R.string.money_placeholder);
                binding.tvBudgetSpent.setText(R.string.money_placeholder);
                binding.tvBudgetRemaining.setText(R.string.money_placeholder);
            }
        });

        // Наблюдаем за списком категорий трат
        viewModel.getCategoriesList().observe(getViewLifecycleOwner(), categories -> {
            List<TripBudgetViewModel.CategoryExpenseModel> list = categories == null
                    ? Collections.<TripBudgetViewModel.CategoryExpenseModel>emptyList()
                    : categories;
            adapter.submitList(list);
            // Диаграмма строится по тем же категориям и в том же режиме ("Весь / Сегодня").
            binding.ivBudgetChart.setData(list);
        });

        // Синхронизация состояния кнопок при программном изменении режима
        viewModel.getCurrentMode().observe(getViewLifecycleOwner(), mode -> {
            if (mode == TripBudgetViewModel.BudgetMode.ALL) {
                binding.toggleGroupBudget.check(R.id.btnTabAll);
            } else {
                binding.toggleGroupBudget.check(R.id.btnTabToday);
            }
        });
    }

    private void updateBudgetUI(BigDecimal planned, BigDecimal spent, BigDecimal remaining) {
        binding.tvBudgetPlanned.setText(requireContext().getString(
                R.string.bel_rub, TripFormats.money(planned)));
        binding.tvBudgetSpent.setText(requireContext().getString(
                R.string.bel_rub, TripFormats.money(spent)));
        binding.tvBudgetRemaining.setText(requireContext().getString(
                R.string.bel_rub, TripFormats.money(remaining)));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding.rvBudgetCategories.setAdapter(null);
        binding = null;
    }
}
