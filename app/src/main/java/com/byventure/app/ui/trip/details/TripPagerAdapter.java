package com.byventure.app.ui.trip.details;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.viewpager2.adapter.FragmentStateAdapter;

import com.byventure.app.ui.trip.budget.TripBudgetFragment;

public class TripPagerAdapter extends FragmentStateAdapter {

    private final long travelId;
    private final boolean publicationMode;
    @Nullable
    private final String title;
    @Nullable
    private final String description;

    /** Архивный режим: Маршрут, Бюджет, События, Билеты. */
    public TripPagerAdapter(@NonNull Fragment fragment, long travelId) {
        this(fragment, travelId, false, null, null);
    }

    /** Режим публикации: Описание, Маршрут, События, Билеты (без бюджета). */
    public TripPagerAdapter(@NonNull Fragment fragment, long travelId,
                            @Nullable String title, @Nullable String description) {
        this(fragment, travelId, true, title, description);
    }

    private TripPagerAdapter(@NonNull Fragment fragment, long travelId,
                             boolean publicationMode, @Nullable String title,
                             @Nullable String description) {
        super(fragment);
        this.travelId = travelId;
        this.publicationMode = publicationMode;
        this.title = title;
        this.description = description;
    }

    @NonNull
    @Override
    public Fragment createFragment(int position) {
        if (publicationMode) {
            switch (position) {
                case 0:
                    return withArgs(new PublicationDescriptionFragment(), title, description);
                case 1:
                    return withTravelId(new TripSummaryFragment());
                case 2:
                    return withTravelId(new TripEventsFragment());
                case 3:
                    return withTravelId(new TripTicketsAndBooksFragment());
                default:
                    return withArgs(new PublicationDescriptionFragment(), title, description);
            }
        }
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

    private Fragment withArgs(Fragment fragment, @Nullable String title,
                              @Nullable String description) {
        Bundle args = new Bundle();
        args.putLong(TripDetailFragment.ARG_TRAVEL_ID, travelId);
        args.putString(TripDetailFragment.ARG_TITLE, title);
        args.putString(TripDetailFragment.ARG_DESCRIPTION, description);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public int getItemCount() {
        return 4;
    }
}
