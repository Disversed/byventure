package com.byventure.app.ui.main;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.byventure.app.R;
import com.byventure.app.data.remote.ApiError;
import com.byventure.app.data.remote.dto.response.BudgetResponse;
import com.byventure.app.data.remote.dto.response.TravelResponse;
import com.byventure.app.databinding.FragmentMainBinding;
import com.byventure.app.ui.trip.details.dialogs.AddReceiptSheetFragment;
import com.byventure.app.ui.trip.model.TripEntry;
import com.byventure.app.ui.trip.model.TripEvent;
import com.byventure.app.ui.trip.model.TripViewModel;
import com.byventure.app.ui.trip.new_trip.common.TripFormats;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Главный экран текущего путешествия (вкладка «Маршруты», когда поездка уже есть).
 *
 * Показывает бюджет поездки, ближайшие точки маршрута и билеты/брони.
 * Все данные берутся из TripViewModel (сервер), демо-данных здесь больше нет.
 */
public class MainFragment extends Fragment {

    private static final String ADD_RECEIPT_TAG = "AddReceiptBottomSheet";
    private static final int TAB_ROUTE = 0;
    private static final int TAB_BUDGET = 1;
    private static final int TAB_TICKETS = 3;

    private FragmentMainBinding binding;
    private TripViewModel viewModel;
    private MainTicketsAdapter ticketsAdapter;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentMainBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        viewModel = new ViewModelProvider(requireActivity()).get(TripViewModel.class);

        setupTicketsAdapter();
        initObservers();
        initListeners();

        viewModel.loadCurrentTrip();
    }

    private void setupTicketsAdapter() {
        ticketsAdapter = new MainTicketsAdapter(this::openDetailsTab);
        binding.rvTickets.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvTickets.setAdapter(ticketsAdapter);
    }

    /**
     * Подписка на изменения данных из ViewModel.
     */
    private void initObservers() {
        viewModel.getTravel().observe(getViewLifecycleOwner(), this::updateTravelHeader);

        viewModel.getBudget().observe(getViewLifecycleOwner(), this::updateBudgetUI);

        viewModel.getEntries().observe(getViewLifecycleOwner(), entries -> {
            ticketsAdapter.submitList(entries);
            updateRouteUI();
        });

        viewModel.getEvents().observe(getViewLifecycleOwner(), events -> updateRouteUI());

        viewModel.getLoadError().observe(getViewLifecycleOwner(), error -> {
            if (error == null) return;
            if (TripViewModel.isTravelNotFound(error)) {
                // Поездку удалили, пока экран был открыт — возвращаемся к созданию маршрута.
                openTripsScreen();
                return;
            }
            Toast.makeText(requireContext(), errorText(error), Toast.LENGTH_LONG).show();
        });
    }

    private void initListeners() {
        binding.cardBudget.setOnClickListener(v -> openDetailsTab(TAB_BUDGET));
        binding.cardRoute.setOnClickListener(v -> openDetailsTab(TAB_ROUTE));
        binding.tvTicketsHeader.setOnClickListener(v -> openDetailsTab(TAB_TICKETS));

        binding.fabAction.setOnClickListener(v -> {
            if (getParentFragmentManager().findFragmentByTag(ADD_RECEIPT_TAG) != null) return;
            new AddReceiptSheetFragment().show(getParentFragmentManager(), ADD_RECEIPT_TAG);
        });
    }

    private void openDetailsTab(int tab) {
        Bundle args = new Bundle();
        args.putInt("initialTab", tab);
        NavHostFragment.findNavController(this)
                .navigate(R.id.action_main_to_tripDetail, args);
    }

    private void openDetailsTab(TripEntry ignored) {
        openDetailsTab(TAB_TICKETS);
    }

    private void openTripsScreen() {
        NavHostFragment.findNavController(this).navigate(
                R.id.tripsFragment,
                null,
                new NavOptions.Builder()
                        .setPopUpTo(R.id.nav_graph, true)
                        .build()
        );
    }

    private void updateTravelHeader(@Nullable TravelResponse travel) {
        if (travel == null) {
            binding.tvTripTitle.setText("");
            binding.tvTripDates.setText("");
            return;
        }
        binding.tvTripTitle.setText(travel.getTitle());
        String dates = travel.getStartDate() != null && travel.getEndDate() != null
                ? travel.getStartDate().format(TripFormats.DATE)
                + " – " + travel.getEndDate().format(TripFormats.DATE)
                : "";
        binding.tvTripDates.setText(dates);
    }

    private void updateBudgetUI(@Nullable BudgetResponse budget) {
        if (budget == null) {
            binding.tvBudgetPlanned.setText(R.string.money_placeholder);
            binding.tvBudgetSpent.setText(R.string.money_placeholder);
            binding.tvBudgetRemaining.setText(R.string.money_placeholder);
            return;
        }
        binding.tvBudgetPlanned.setText(requireContext().getString(
                R.string.bel_rub, TripFormats.money(budget.getTotalAmount())));
        binding.tvBudgetSpent.setText(requireContext().getString(
                R.string.bel_rub, TripFormats.money(budget.getSpentAmount())));
        binding.tvBudgetRemaining.setText(requireContext().getString(
                R.string.bel_rub, TripFormats.money(budget.getRemainingAmount())));
    }

    /**
     * Ближайшие две точки маршрута: первая — «текущая» (ближайшая по времени),
     * вторая — следующая за ней. В маршрут входят события и билеты/брони.
     */
    private void updateRouteUI() {
        List<RoutePoint> points = new ArrayList<>();

        List<TripEvent> events = viewModel.getEvents().getValue();
        if (events != null) {
            for (TripEvent event : events) {
                points.add(new RoutePoint(
                        event.getDate().atTime(event.getTime()),
                        event.getTitle(),
                        event.getTime()
                ));
            }
        }

        List<TripEntry> entries = viewModel.getEntries().getValue();
        if (entries != null) {
            for (TripEntry entry : entries) {
                points.add(new RoutePoint(
                        entry.getDate().atTime(entry.getFromTime()),
                        entry.getTitle(),
                        entry.getFromTime()
                ));
            }
        }

        Collections.sort(points, Comparator.comparing(p -> p.dateTime));

        if (points.isEmpty()) {
            binding.tvRouteCurrentTitle.setText(R.string.route_no_points);
            binding.tvRouteCurrentTime.setText(R.string.route_empty_time);
            binding.tvRouteNextTitle.setText(R.string.route_empty_time);
            binding.tvRouteNextTime.setText(R.string.route_empty_time);
            return;
        }

        LocalDateTime now = LocalDateTime.now();
        int currentIndex = 0;
        for (int i = 0; i < points.size(); i++) {
            if (!points.get(i).dateTime.isBefore(now)) {
                currentIndex = i;
                break;
            }
        }

        RoutePoint current = points.get(currentIndex);
        binding.tvRouteCurrentTitle.setText(current.title);
        binding.tvRouteCurrentTime.setText(current.time.format(TripFormats.TIME));

        if (currentIndex + 1 < points.size()) {
            RoutePoint next = points.get(currentIndex + 1);
            binding.tvRouteNextTitle.setText(next.title);
            binding.tvRouteNextTime.setText(next.time.format(TripFormats.TIME));
        } else {
            binding.tvRouteNextTitle.setText(R.string.route_empty_time);
            binding.tvRouteNextTime.setText(R.string.route_empty_time);
        }
    }

    private String errorText(ApiError error) {
        if (error.isNetworkError()) {
            return getString(R.string.auth_error_network);
        }
        return error.getMessage().isEmpty()
                ? getString(R.string.auth_error_server)
                : error.getMessage();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding.rvTickets.setAdapter(null);
        binding = null;
    }

    private static final class RoutePoint {
        final LocalDateTime dateTime;
        final String title;
        final LocalTime time;

        RoutePoint(LocalDateTime dateTime, String title, LocalTime time) {
            this.dateTime = dateTime;
            this.title = title;
            this.time = time;
        }
    }
}
