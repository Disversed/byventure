package com.byventure.app.ui.trip.new_trip.summary;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavController;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.byventure.app.R;
import com.byventure.app.data.remote.ApiError;
import com.byventure.app.databinding.FragmentNewTripSummaryBinding;
import com.byventure.app.ui.trip.new_trip.NewTripViewModel;
import com.byventure.app.ui.trip.summary.SummaryAdapter;

public class NewTripSummaryFragment extends Fragment {

    private FragmentNewTripSummaryBinding binding;
    private NewTripViewModel viewModel;
    private boolean saving;
    private boolean hasRows;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentNewTripSummaryBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        viewModel = new ViewModelProvider(requireActivity()).get(NewTripViewModel.class);

        SummaryAdapter adapter = new SummaryAdapter();
        binding.rvSummary.setAdapter(adapter);

        viewModel.getSummaryRows().observe(getViewLifecycleOwner(), rows -> {
            adapter.submitList(rows);
            hasRows = rows != null && !rows.isEmpty();
            updateSaveButton();
        });

        viewModel.getSaving().observe(getViewLifecycleOwner(), value -> {
            saving = Boolean.TRUE.equals(value);
            updateSaveButton();
        });

        viewModel.getSaveResult().observe(getViewLifecycleOwner(), result -> {
            if (result == null) return;

            if (result.isSuccess()) {
                viewModel.clearSaveResult();
                Toast.makeText(requireContext(), R.string.summary_saved, Toast.LENGTH_LONG).show();

                // Введённые данные больше не нужны: следующий маршрут начнётся с чистого листа.
                viewModel.reset();
                returnToTrips();
            } else {
                showSaveError(result.getError());
                viewModel.clearSaveResult();
            }
        });

        binding.btnSave.setOnClickListener(v -> {
            if (saving || !hasRows) return;
            binding.btnSave.setText(R.string.summary_saving);
            viewModel.saveCurrentTrip();
        });
    }

    private void updateSaveButton() {
        binding.btnSave.setEnabled(hasRows && !saving);
        binding.btnSave.setText(saving ? R.string.summary_saving : R.string.summary_save);
    }

    private void showSaveError(@Nullable ApiError error) {
        if (error == null) return;

        String message;
        if (error.isNetworkError()) {
            message = getString(R.string.auth_error_network);
        } else {
            String serverMessage = error.getMessage();
            message = getString(R.string.summary_save_error,
                    serverMessage.isEmpty()
                            ? getString(R.string.summary_save_invalid_data)
                            : serverMessage);
        }
        Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
    }

    /**
     * Возвращает на вкладку «Маршруты».
     *
     * Сейчас это снова экран создания (TripsFragment). Когда появится
     * отображение текущего путешествия, здесь можно перейти сразу на MainFragment
     * или оставить возврат на TripsFragment — он сам решит, что показать.
     */
    private void returnToTrips() {
        NavController navController = NavHostFragment.findNavController(this);
        if (!navController.popBackStack(R.id.tripsFragment, false)) {
            navController.navigate(
                    R.id.tripsFragment,
                    null,
                    new NavOptions.Builder()
                            .setPopUpTo(R.id.nav_graph, true)
                            .build()
            );
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding.rvSummary.setAdapter(null);
        binding = null;
    }
}
