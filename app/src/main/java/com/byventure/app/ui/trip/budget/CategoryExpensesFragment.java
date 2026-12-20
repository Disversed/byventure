package com.byventure.app.ui.trip.budget;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.byventure.app.R;
import com.byventure.app.data.remote.ApiCallback;
import com.byventure.app.data.remote.ApiError;
import com.byventure.app.data.remote.dto.response.ExpenseResponse;
import com.byventure.app.databinding.FragmentCategoryExpensesBinding;
import com.byventure.app.ui.trip.model.TripViewModel;
import com.byventure.app.ui.trip.new_trip.common.TripFormats;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * Экран трат одной категории бюджета.
 *
 * Открывается по нажатию на строку категории на вкладке "Бюджет".
 * Данные берутся из того же TripViewModel (GET /travels/{id}/expenses),
 * поэтому после добавления новой траты список и сумма обновляются автоматически.
 */
public class CategoryExpensesFragment extends Fragment {

    public static final String ARG_CATEGORY_ID = "categoryId";
    public static final String ARG_CATEGORY_NAME = "categoryName";
    public static final String ARG_CATEGORY_CODE = "categoryCode";

    private FragmentCategoryExpensesBinding binding;
    private TripViewModel viewModel;
    private CategoryExpensesAdapter adapter;
    private int categoryId = -1;
    @Nullable private String categoryName;
    @Nullable private String categoryCode;

    public static Bundle args(@Nullable Integer categoryId,
                              @Nullable String categoryName,
                              @Nullable String categoryCode) {
        Bundle args = new Bundle();
        args.putInt(ARG_CATEGORY_ID, categoryId == null ? -1 : categoryId);
        args.putString(ARG_CATEGORY_NAME, categoryName);
        args.putString(ARG_CATEGORY_CODE, categoryCode);
        return args;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Bundle args = getArguments();
        if (args != null) {
            categoryId = args.getInt(ARG_CATEGORY_ID, -1);
            categoryName = args.getString(ARG_CATEGORY_NAME);
            categoryCode = args.getString(ARG_CATEGORY_CODE);
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentCategoryExpensesBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(requireActivity()).get(TripViewModel.class);

        adapter = new CategoryExpensesAdapter(this::confirmDelete);
        binding.rvExpenses.setAdapter(adapter);

        setupHeader();

        viewModel.getExpenses().observe(getViewLifecycleOwner(), this::render);
        viewModel.loadCurrentTrip();
    }

    private void setupHeader() {
        BudgetCategory category = BudgetCategory.fromCode(categoryCode);
        if (category != null) {
            binding.ivCategoryIcon.setImageResource(category.coloredIconRes());
            binding.ivCategoryIcon.setVisibility(View.VISIBLE);
            binding.tvCategoryTitle.setText(category.labelRes);
        } else {
            binding.ivCategoryIcon.setVisibility(View.GONE);
            binding.tvCategoryTitle.setText(categoryName == null
                    ? getString(R.string.category_expenses_title)
                    : categoryName);
        }
    }

    private void render(@Nullable List<ExpenseResponse> allExpenses) {
        List<ExpenseResponse> filtered = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        if (allExpenses != null) {
            for (ExpenseResponse expense : allExpenses) {
                if (expense == null || !Objects.equals(expense.getCategoryId(), categoryId)) continue;
                filtered.add(expense);
                if (expense.getAmount() != null) total = total.add(expense.getAmount());
            }
        }
        Collections.sort(filtered, EXPENSE_ORDER);

        adapter.submitList(filtered);
        binding.tvCategoryTotal.setText(getString(
                R.string.category_expenses_total,
                getString(R.string.bel_rub, TripFormats.money(total))
        ));

        boolean empty = filtered.isEmpty();
        binding.tvEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        binding.rvExpenses.setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    /** Подтверждение перед удалением траты. */
    private void confirmDelete(ExpenseResponse expense) {
        if (expense == null || expense.getId() == null) return;
        String title = expense.getTitle() == null ? "" : expense.getTitle();
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.expense_delete_title)
                .setMessage(getString(R.string.expense_delete_message, title))
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.action_delete, (dialog, which) -> deleteExpense(expense))
                .show();
    }

    private void deleteExpense(ExpenseResponse expense) {
        viewModel.removeExpense(expense.getId(), new ApiCallback<Void>() {
            @Override
            public void onSuccess(Void data) {
                // Список и бюджет обновляются через LiveData TripViewModel.
            }

            @Override
            public void onError(ApiError error) {
                if (!isAdded() || binding == null) return;
                Toast.makeText(requireContext(), errorText(error), Toast.LENGTH_LONG).show();
            }
        });
    }

    private String errorText(ApiError error) {
        if (error.isNetworkError()) return getString(R.string.auth_error_network);
        if (!error.getFieldErrors().isEmpty()) {
            return error.getFieldErrors().values().iterator().next();
        }
        return error.getMessage().isEmpty() ? getString(R.string.auth_error_server) : error.getMessage();
    }

    /** Свежие траты сверху, при равной дате - с большим id выше. */
    private static final Comparator<ExpenseResponse> EXPENSE_ORDER = (a, b) -> {
        LocalDate da = a.getExpenseDate() == null ? LocalDate.MIN : a.getExpenseDate();
        LocalDate db = b.getExpenseDate() == null ? LocalDate.MIN : b.getExpenseDate();
        int byDate = db.compareTo(da);
        if (byDate != 0) return byDate;
        long idA = a.getId() == null ? 0L : a.getId();
        long idB = b.getId() == null ? 0L : b.getId();
        return Long.compare(idB, idA);
    };

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding.rvExpenses.setAdapter(null);
        binding = null;
    }
}
