package com.byventure.app.ui.trip.details.dialogs;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.byventure.app.R;
import com.byventure.app.data.remote.ApiCallback;
import com.byventure.app.data.remote.ApiError;
import com.byventure.app.data.remote.dto.response.BudgetResponse;
import com.byventure.app.databinding.SheetChangeBudgetBinding;
import com.byventure.app.ui.trip.model.TripViewModel;
import com.byventure.app.ui.auth.logic.SimpleTextWatcher;
import com.byventure.app.ui.trip.new_trip.common.TripFormats;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;

import java.math.BigDecimal;

/**
 * Попап изменения общего бюджета поездки.
 * Меняет только сумму (PUT /travels/{id}/budget с categoryIds = null),
 * набор категорий поездки остаётся прежним.
 */
public class ChangeBudgetSheetFragment extends BottomSheetDialogFragment {

    private SheetChangeBudgetBinding binding;
    private TripViewModel viewModel;
    private boolean saving;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = SheetChangeBudgetBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(requireActivity()).get(TripViewModel.class);

        BudgetResponse budget = viewModel.getBudget().getValue();
        if (budget != null && budget.getTotalAmount() != null) {
            binding.etReceiptSum.setText(TripFormats.money(budget.getTotalAmount()));
        }

        binding.btnClose.setOnClickListener(v -> {
            if (!saving) dismiss();
        });

        binding.etReceiptSum.addTextChangedListener(new SimpleTextWatcher() {
            @Override
            protected void onChanged(String text) {
                binding.tilBudget.setError(null);
            }
        });

        binding.btnChangeBudget.setOnClickListener(v -> submit());
    }

    private void submit() {
        if (saving) return;
        binding.tilBudget.setError(null);

        String raw = binding.etReceiptSum.getText() == null
                ? ""
                : binding.etReceiptSum.getText().toString().trim().replace(',', '.');
        if (raw.isEmpty()) {
            binding.tilBudget.setError(getString(R.string.error_budget_empty));
            return;
        }

        BigDecimal amount;
        try {
            amount = new BigDecimal(raw);
        } catch (NumberFormatException e) {
            binding.tilBudget.setError(getString(R.string.error_budget_invalid));
            return;
        }
        if (amount.signum() <= 0) {
            binding.tilBudget.setError(getString(R.string.error_budget_positive));
            return;
        }
        if (amount.scale() > 2) {
            binding.tilBudget.setError(getString(R.string.error_budget_scale));
            return;
        }
        if (amount.compareTo(TripViewModel.MAX_BUDGET) > 0) {
            binding.tilBudget.setError(getString(R.string.error_budget_max));
            return;
        }

        setSaving(true);
        viewModel.updateBudget(amount, new ApiCallback<BudgetResponse>() {
            @Override
            public void onSuccess(BudgetResponse data) {
                if (binding == null) return;
                setSaving(false);
                dismiss();
            }

            @Override
            public void onError(ApiError error) {
                if (binding == null) return;
                setSaving(false);

                String fieldError = error.getFieldErrors().get("totalAmount");
                if (fieldError != null) {
                    binding.tilBudget.setError(fieldError);
                    return;
                }
                Toast.makeText(requireContext(), errorText(error), Toast.LENGTH_LONG).show();
            }
        });
    }

    private void setSaving(boolean value) {
        saving = value;
        binding.btnChangeBudget.setEnabled(!value);
        binding.btnChangeBudget.setText(value ? R.string.budget_update_saving : R.string.action_save);
    }

    private String errorText(ApiError error) {
        if (error.isNetworkError()) return getString(R.string.auth_error_network);
        return error.getMessage().isEmpty()
                ? getString(R.string.auth_error_server)
                : error.getMessage();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
