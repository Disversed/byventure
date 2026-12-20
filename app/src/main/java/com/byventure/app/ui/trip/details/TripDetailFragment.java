package com.byventure.app.ui.trip.details;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import com.byventure.app.databinding.FragmentTripDetailBinding;
import com.byventure.app.ui.trip.model.TripViewModel;
import com.google.android.material.tabs.TabLayoutMediator;

public class TripDetailFragment extends Fragment {

    private FragmentTripDetailBinding binding;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = FragmentTripDetailBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Если экран открыт не с главного экрана (например, после пересоздания),
        // данные текущей поездки уже лежат в TripViewModel; повторный запрос не нужен.
        TripViewModel tripViewModel =
                new ViewModelProvider(requireActivity()).get(TripViewModel.class);
        tripViewModel.loadCurrentTrip();

        TripPagerAdapter pagerAdapter = new TripPagerAdapter(this);
        binding.viewPager.setAdapter(pagerAdapter);

        String[] titles = new String[]{"Маршрут", "Бюджет", "События", "Билеты"};

        new TabLayoutMediator(binding.tabLayout, binding.viewPager, (tab, position) -> {
            tab.setText(titles[position]);
        }).attach();

        // Какую вкладку открыть: 0 — маршрут, 1 — бюджет, 2 — события, 3 — билеты.
        // При пересоздании (поворот экрана) оставляем вкладку, которую восстановил ViewPager.
        int initialTab = getArguments() == null ? 0 : getArguments().getInt("initialTab", 0);
        if (savedInstanceState == null && initialTab >= 0 && initialTab < titles.length) {
            binding.viewPager.setCurrentItem(initialTab, false);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}