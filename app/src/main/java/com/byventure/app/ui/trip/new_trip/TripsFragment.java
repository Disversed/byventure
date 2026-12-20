package com.byventure.app.ui.trip.new_trip;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.fragment.NavHostFragment;

import com.byventure.app.R;
import com.byventure.app.data.remote.ApiError;
import com.byventure.app.data.remote.dto.response.TravelResponse;
import com.byventure.app.databinding.FragmentTripsBinding;
import com.byventure.app.ui.trip.model.TripViewModel;
import com.byventure.app.ui.trip.new_trip.dates.NewTripDatesBottomSheet;

/**
 * Вкладка "Маршруты".
 *
 * При открытии проверяет, есть ли у пользователя текущая поездка
 * (GET /api/v1/travels/current):
 *  - если поездка есть, открывает MainFragment (экран текущего путешествия)
 *  - если 404 TRAVEL_NOT_FOUND, показывает создание нового маршрута.
 */
public class TripsFragment extends Fragment {

    private FragmentTripsBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentTripsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        NewTripViewModel newTripViewModel =
                new ViewModelProvider(requireActivity()).get(NewTripViewModel.class);
        TripViewModel tripViewModel =
                new ViewModelProvider(requireActivity()).get(TripViewModel.class);

        binding.btnCreate.setOnClickListener(v -> {
            if (getChildFragmentManager().findFragmentByTag(NewTripDatesBottomSheet.TAG) != null) return;
            newTripViewModel.reset();
            new NewTripDatesBottomSheet().show(getChildFragmentManager(), NewTripDatesBottomSheet.TAG);
        });

        // попап сообщает, что даты введены -> переход на «Бюджет»
        getChildFragmentManager().setFragmentResultListener(
                NewTripDatesBottomSheet.RESULT_KEY, getViewLifecycleOwner(),
                (key, bundle) -> NavHostFragment.findNavController(this)
                        .navigate(R.id.action_trips_to_budget));

        // ---- Определяем, что показать: текущую поездку или создание новой ----
        // Пока идёт проверка, кнопку создания блокируем, чтобы не начать мастер
        // одновременно с переходом на уже существующую поездку.
        tripViewModel.getLoading().observe(getViewLifecycleOwner(), loading -> {
            boolean busy = Boolean.TRUE.equals(loading);
            binding.btnCreate.setEnabled(!busy);
        });

        tripViewModel.getTravel().observe(getViewLifecycleOwner(), this::openCurrentTripIfPresent);

        tripViewModel.getLoadError().observe(getViewLifecycleOwner(), error -> {
            if (error == null || TripViewModel.isTravelNotFound(error)) return;
            showLoadError(error);
        });

        tripViewModel.loadCurrentTrip();
    }

    private void openCurrentTripIfPresent(@Nullable TravelResponse travel) {
        if (travel == null || binding == null) return;
        if (NavHostFragment.findNavController(this).getCurrentDestination() == null) return;
        NavHostFragment.findNavController(this).navigate(R.id.action_trips_to_main);
    }

    private void showLoadError(ApiError error) {
        if (binding == null) return;
        String message = error.isNetworkError()
                ? getString(R.string.auth_error_network)
                : error.getMessage().isEmpty()
                ? getString(R.string.auth_error_server)
                : error.getMessage();
        Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
