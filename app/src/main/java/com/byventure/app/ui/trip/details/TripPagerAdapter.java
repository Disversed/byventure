package com.byventure.app.ui.trip.details;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.adapter.FragmentStateAdapter;

import com.byventure.app.ui.trip.budget.TripBudgetFragment;

public class TripPagerAdapter extends FragmentStateAdapter {

    private final long travelId;

    public TripPagerAdapter(@NonNull Fragment fragment, long travelId) {
        super(fragment);
        this.travelId = travelId;
    }

    @NonNull
    @Override
    public Fragment createFragment(int position) {
        switch (position) {
            case 0:
                return withTravelId(new TripSummaryFragment());
            case 1:
                return withTravelId(new TripBudgetFragment());
            case 2:
                return withTravelId(new TripEventsFragment());
            case 3:
                return withTravelId(new TripTicketsAndBooksFragment());
            default:
                return withTravelId(new TripSummaryFragment());
        }
    }

    private Fragment withTravelId(Fragment fragment) {
        Bundle args = new Bundle();
        args.putLong(TripDetailFragment.ARG_TRAVEL_ID, travelId);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public int getItemCount() {
        return 4;
    }
}
