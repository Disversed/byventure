package com.byventure.app.ui.trip.details;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.viewpager2.widget.ViewPager2;

import com.byventure.app.R;
import com.byventure.app.databinding.FragmentTripDetailBinding;
import com.byventure.app.data.remote.dto.response.TravelResponse;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;

/** Экран архивной поездки: шапка, 4 вкладки, фиксированная кнопка «Опубликовать». */
public class TripDetailFragment extends Fragment {

    public static final String ARG_TRAVEL_ID = "travelId";
    public static final String ARG_TITLE = "title";

    private FragmentTripDetailBinding binding;
    private TripDetailViewModel viewModel;
    private TabLayoutMediator tabMediator;
    private ViewPager2.OnPageChangeCallback pageChangeCallback;
    private long travelId = -1L;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentTripDetailBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        Bundle args = getArguments();
        travelId = args == null ? -1L : args.getLong(ARG_TRAVEL_ID, -1L);
        String title = args == null ? null : args.getString(ARG_TITLE);
        binding.tvTripTitle.setText(TripDetailFormat.textOr(
                title, getString(R.string.trip_detail_title_fallback)));

        binding.ivBack.setOnClickListener(v -> {
            if (getActivity() != null) {
                getActivity().getOnBackPressedDispatcher().onBackPressed();
            }
        });

        // Кнопка визуальная и не выполняет действий.
        binding.bottomBar.btnBottomAction.setText(R.string.trip_detail_publish);
        binding.bottomBar.btnBottomAction.setOnClickListener(null);

        viewModel = new ViewModelProvider(this).get(TripDetailViewModel.class);
        viewModel.load(travelId);

        viewModel.getTravelState().observe(getViewLifecycleOwner(), state -> {
            if (state != null && state.status == SectionState.Status.SUCCESS
                    && state.data != null) {
                TravelResponse travel = state.data;
                if (TripDetailFormat.hasText(travel.getTitle())) {
                    binding.tvTripTitle.setText(travel.getTitle().trim());
                }
            }
        });

        TripPagerAdapter pagerAdapter = new TripPagerAdapter(this, travelId);
        binding.viewPager.setAdapter(pagerAdapter);

        String[] titles = new String[]{
                getString(R.string.trip_detail_tab_route),
                getString(R.string.trip_detail_tab_budget),
                getString(R.string.trip_detail_tab_events),
                getString(R.string.trip_detail_tab_tickets)
        };

        binding.tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                styleTab(tab, true);
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
                styleTab(tab, false);
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
            }
        });

        tabMediator = new TabLayoutMediator(binding.tabLayout, binding.viewPager, (tab, position) -> {
            View custom = LayoutInflater.from(requireContext())
                    .inflate(R.layout.item_trip_tab, binding.tabLayout, false);
            TextView tv = custom.findViewById(R.id.tvTabTitle);
            tv.setText(titles[position]);
            tab.setCustomView(custom);
        });
        tabMediator.attach();

        for (int i = 0; i < binding.tabLayout.getTabCount(); i++) {
            TabLayout.Tab tab = binding.tabLayout.getTabAt(i);
            if (tab != null) {
                styleTab(tab, i == binding.viewPager.getCurrentItem());
            }
        }

        pageChangeCallback = new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                if (binding == null) return;
                TabLayout.Tab tab = binding.tabLayout.getTabAt(position);
                if (tab != null) tab.select();
            }
        };
        binding.viewPager.registerOnPageChangeCallback(pageChangeCallback);
    }

    private void styleTab(@Nullable TabLayout.Tab tab, boolean selected) {
        if (tab == null) return;
        View custom = tab.getCustomView();
        if (custom == null) return;
        custom.setSelected(selected);
        TextView tv = custom.findViewById(R.id.tvTabTitle);
        if (tv != null) {
            tv.setSelected(selected);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (tabMediator != null) {
            tabMediator.detach();
            tabMediator = null;
        }
        if (pageChangeCallback != null) {
            binding.viewPager.unregisterOnPageChangeCallback(pageChangeCallback);
            pageChangeCallback = null;
        }
        binding.viewPager.setAdapter(null);
        binding = null;
    }
}
