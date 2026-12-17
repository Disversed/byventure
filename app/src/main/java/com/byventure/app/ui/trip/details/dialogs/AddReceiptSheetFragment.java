package com.byventure.app.ui.trip.details.dialogs;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.byventure.app.R;
import com.byventure.app.data.remote.ApiCallback;
import com.byventure.app.data.remote.ApiError;
import com.byventure.app.data.remote.dto.response.BudgetCategoryBreakdownResponse;
import com.byventure.app.data.remote.dto.response.BudgetResponse;
import com.byventure.app.data.remote.dto.response.ExpenseResponse;
import com.byventure.app.databinding.SheetAddReceiptBinding;
import com.byventure.app.ui.trip.budget.BudgetCategory;
import com.byventure.app.ui.trip.model.TripViewModel;
import com.byventure.app.ui.auth.logic.SimpleTextWatcher;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import androidx.core.content.ContextCompat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * Попап «Добавить чек»: создаёт трату по текущей поездке
 * (POST /api/v1/travels/{travelId}/expenses) и обновляет бюджет.
 *
 * Категории — только выбранные в бюджете поездки; дата траты — сегодня.
 */
public class AddReceiptSheetFragment extends BottomSheetDialogFragment {

    private SheetAddReceiptBinding binding;
    private TripViewModel viewModel;
    private ExpenseCategoryAdapter categoryAdapter;
    @Nullable private BudgetCategory selectedCategory;
    private boolean saving;
    private boolean hasCategories;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = SheetAddReceiptBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(requireActivity()).get(TripViewModel.class);

        // горизонтальный список категорий
        categoryAdapter = new ExpenseCategoryAdapter(category -> {
            selectedCategory = category;
            setCategoryError(null);
        });
        binding.rvCategories.setLayoutManager(
                new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false));
        binding.rvCategories.setAdapter(categoryAdapter);

        // Категории доступны только после загрузки бюджета поездки.
        viewModel.getBudget().observe(getViewLifecycleOwner(), this::bindCategories);
        viewModel.loadCurrentTrip();

        binding.btnClose.setOnClickListener(v -> {
            if (!saving) dismiss();
        });

        binding.etReceiptName.addTextChangedListener(new SimpleTextWatcher() {
            @Override
            protected void onChanged(String text) {
                binding.tilName.setError(null);
            }
        });
        binding.etReceiptSum.addTextChangedListener(new SimpleTextWatcher() {
            @Override
            protected void onChanged(String text) {
                binding.tilSum.setError(null);
            }
        });

        binding.btnAddReceipt.setOnClickListener(v -> submit());
        updateButtonState();
    }

    private void bindCategories(@Nullable BudgetResponse budget) {
        if (binding == null) return;
        List<BudgetCategory> categories = viewModel.getSelectedCategoryList();
        hasCategories = !categories.isEmpty();
        categoryAdapter.submit(categories);

        if (selectedCategory != null && !categories.contains(selectedCategory)) {
            selectedCategory = null;
            categoryAdapter.clearSelection();
        }

        if (!hasCategories) {
            binding.tvCategoryHelper.setText(R.string.receipt_no_categories);
            binding.tvCategoryHelper.setTextColor(ContextCompat.getColor(
                    requireContext(), R.color.error));
        } else {
            setCategoryError(null);
        }
        updateButtonState();
    }

    private void submit() {
        if (saving) return;
        binding.tilName.setError(null);
        binding.tilSum.setError(null);
        setCategoryError(null);

        if (!hasCategories) {
            showToast(getString(R.string.receipt_no_categories));
            return;
        }

        String title = binding.etReceiptName.getText() == null
                ? ""
                : binding.etReceiptName.getText().toString().trim();
        if (title.isEmpty()) {
            binding.tilName.setError(getString(R.string.error_title_empty));
            return;
        }
        if (title.length() > 100) {
            binding.tilName.setError(getString(R.string.error_title_long, 100));
            return;
        }

        String raw = binding.etReceiptSum.getText() == null
                ? ""
                : binding.etReceiptSum.getText().toString().trim().replace(',', '.');
        if (raw.isEmpty()) {
            binding.tilSum.setError(getString(R.string.error_budget_empty));
            return;
        }
        BigDecimal amount;
        try {
            amount = new BigDecimal(raw);
        } catch (NumberFormatException e) {
            binding.tilSum.setError(getString(R.string.error_budget_invalid));
            return;
        }
        if (amount.signum() <= 0) {
            binding.tilSum.setError(getString(R.string.error_budget_positive));
            return;
        }
        if (amount.scale() > 2) {
            binding.tilSum.setError(getString(R.string.error_budget_scale));
            return;
        }
        if (amount.compareTo(TripViewModel.MAX_BUDGET) > 0) {
            binding.tilSum.setError(getString(R.string.error_budget_max));
            return;
        }

        if (selectedCategory == null) {
            setCategoryError(getString(R.string.receipt_select_category_error));
            return;
        }
        Integer categoryId = categoryIdFor(selectedCategory);
        if (categoryId == null) {
            setCategoryError(getString(R.string.receipt_select_category_error));
            return;
        }

        setSaving(true);
        viewModel.addExpense(categoryId, title, amount, LocalDate.now(),
                new ApiCallback<ExpenseResponse>() {
                    @Override
                    public void onSuccess(ExpenseResponse data) {
                        if (binding == null) return;
                        setSaving(false);
                        dismiss();
                    }

                    @Override
                    public void onError(ApiError error) {
                        if (binding == null) return;
                        setSaving(false);
                        showServerError(error);
                    }
                });
    }

    @Nullable
    private Integer categoryIdFor(BudgetCategory category) {
        BudgetResponse budget = viewModel.getBudget().getValue();
        if (budget == null || budget.getCategories() == null) return null;
        for (BudgetCategoryBreakdownResponse item : budget.getCategories()) {
            if (item.getCode() != null && item.getCode().equalsIgnoreCase(category.name())) {
                return item.getId();
            }
        }
        return null;
    }

    private void showServerError(ApiError error) {
        Map<String, String> fields = error.getFieldErrors();
        String titleError = fields.get("title");
        String amountError = fields.get("amount");
        String categoryError = fields.get("categoryId");
        if (titleError != null) binding.tilName.setError(titleError);
        if (amountError != null) binding.tilSum.setError(amountError);
        if (categoryError != null) setCategoryError(categoryError);

        if (titleError == null && amountError == null && categoryError == null) {
            showToast(error.isNetworkError()
                    ? getString(R.string.auth_error_network)
                    : error.getMessage().isEmpty()
                    ? getString(R.string.auth_error_server)
                    : error.getMessage());
        }
    }

    private void setCategoryError(@Nullable String error) {
        if (binding == null) return;
        if (error == null) {
            binding.tvCategoryHelper.setText(R.string.receipt_category_helper);
            binding.tvCategoryHelper.setTextColor(ContextCompat.getColor(
                    requireContext(), R.color.secondary_text));
        } else {
            binding.tvCategoryHelper.setText(error);
            binding.tvCategoryHelper.setTextColor(ContextCompat.getColor(
                    requireContext(), R.color.error));
        }
    }

    private void setSaving(boolean value) {
        saving = value;
        updateButtonState();
        binding.btnAddReceipt.setText(value ? R.string.receipt_saving : R.string.action_add);
    }

    private void updateButtonState() {
        if (binding == null) return;
        binding.btnAddReceipt.setEnabled(!saving && hasCategories);
    }

    private void showToast(String message) {
        Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding.rvCategories.setAdapter(null);
        binding = null;
    }
}
