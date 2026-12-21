package com.byventure.app.ui.profile;


import androidx.lifecycle.ViewModelProvider;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;

import com.byventure.app.R;
import com.byventure.app.data.remote.ApiCallback;
import com.byventure.app.data.remote.ApiClient;
import com.byventure.app.data.remote.ApiError;
import com.byventure.app.data.remote.SessionManager;
import com.byventure.app.data.remote.dto.response.TravelListItemResponse;
import com.byventure.app.data.remote.dto.response.UserResponse;
import com.byventure.app.data.repository.TripRepository;
import com.byventure.app.ui.trip.details.TripDetailFormat;
import com.byventure.app.ui.trip.details.TripDetailFragment;
import com.google.android.material.button.MaterialButtonToggleGroup;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

public class ProfileFragment extends Fragment {

    private ProfileViewModel viewModel;

    private MaterialButtonToggleGroup profileTabs;

    private View pagePublications;
    private View pageArchive;
    private View pageFavourites;


    private TripRepository tripRepository;
    private LinearLayout archivedTripsContainer;
    private TextView tvArchiveEmpty;

    private boolean archiveLoading = false;

    private final DateTimeFormatter dateFormatter =
            DateTimeFormatter.ofPattern("d MMMM yyyy", new Locale("ru"));


    public static ProfileFragment newInstance() {
        return new ProfileFragment();
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        return inflater.inflate(
                R.layout.fragment_profile,
                container,
                false
        );
    }

    @Override
    public void onViewCreated(
            @NonNull View view,
            @Nullable Bundle savedInstanceState
    ) {
        super.onViewCreated(view, savedInstanceState);

        // Получаем ViewModel
        viewModel = new ViewModelProvider(this)
                .get(ProfileViewModel.class);

        tripRepository = new TripRepository(requireContext());

        // Находим элементы интерфейса
        profileTabs = view.findViewById(R.id.profileTabs);

        pagePublications = view.findViewById(R.id.pagePublications);
        pageArchive = view.findViewById(R.id.pageArchive);
        pageFavourites = view.findViewById(R.id.pageFavourites);


        archivedTripsContainer = pageArchive.findViewById(R.id.archivedTripsContainer);
        tvArchiveEmpty = pageArchive.findViewById(R.id.tvArchiveEmpty);

        // Обрабатываем нажатия на вкладки
        profileTabs.addOnButtonCheckedListener(
                (group, checkedId, isChecked) -> {

                    if (!isChecked) {
                        return;
                    }

                    if (checkedId == R.id.btnPublications) {
                        viewModel.selectTab(
                                ProfileViewModel.TAB_PUBLICATIONS
                        );

                    } else if (checkedId == R.id.btnArchive) {
                        viewModel.selectTab(
                                ProfileViewModel.TAB_ARCHIVE
                        );

                    } else if (checkedId == R.id.btnFavourites) {
                        viewModel.selectTab(
                                ProfileViewModel.TAB_FAVOURITES
                        );
                    }
                }
        );

        // Следим за выбранной вкладкой
        viewModel.getSelectedTab().observe(
                getViewLifecycleOwner(),
                this::showSelectedTab
        );
    }






    // Показываем нужную страницу
    private void showSelectedTab(Integer tab) {

        if (tab == null) {
            return;
        }

        pagePublications.setVisibility(View.GONE);
        pageArchive.setVisibility(View.GONE);
        pageFavourites.setVisibility(View.GONE);

        switch (tab) {

            case ProfileViewModel.TAB_PUBLICATIONS:
                pagePublications.setVisibility(View.VISIBLE);

                if (profileTabs.getCheckedButtonId() != R.id.btnPublications) {
                    profileTabs.check(R.id.btnPublications);
                }
                break;

            case ProfileViewModel.TAB_ARCHIVE:
                pageArchive.setVisibility(View.VISIBLE);

                if (profileTabs.getCheckedButtonId() != R.id.btnArchive) {
                    profileTabs.check(R.id.btnArchive);
                }

                loadArchivedTrpis();

                break;

            case ProfileViewModel.TAB_FAVOURITES:
                pageFavourites.setVisibility(View.VISIBLE);

                if (profileTabs.getCheckedButtonId() != R.id.btnFavourites) {
                    profileTabs.check(R.id.btnFavourites);
                }
                break;
        }
    }


    private void loadArchivedTrpis(){
        if (archiveLoading){
            return;
        }

        archiveLoading = true;

        tvArchiveEmpty.setVisibility(View.VISIBLE);
        tvArchiveEmpty.setText("Загрузка архива...");
        archivedTripsContainer.removeAllViews();

        // Получаем ID авторизованного пользователя.
        SessionManager sessionManager =
                ApiClient.get(requireContext()).sessionManager();

        UserResponse user = sessionManager.getUser();

        if (user == null || user.getId() == null) {

            archiveLoading = false;

            tvArchiveEmpty.setText(
                    "Не удалось определить пользователя"
            );

            return;
        }

        // Запускаем автоматическую архивацию.
        tripRepository.loadArchivedTravels(
                user.getId(),
                new ApiCallback<List<TravelListItemResponse>>() {

                    @Override
                    public void onSuccess(
                            List<TravelListItemResponse> travels
                    ) {

                        if (!isAdded()) {
                            return;
                        }

                        archiveLoading = false;

                        displayArchivedTrips(travels);
                    }

                    @Override
                    public void onError(ApiError error) {

                        if (!isAdded()) {
                            return;
                        }

                        archiveLoading = false;

                        String message = error.getMessage();

                        if (message == null || message.isEmpty()) {
                            message = "Не удалось загрузить архив";
                        }

                        tvArchiveEmpty.setVisibility(View.VISIBLE);
                        tvArchiveEmpty.setText(message);
                    }
                }
        );
    }

    /**
     * Отображает полученные путешествия.
     */
    private void displayArchivedTrips(
            List<TravelListItemResponse> travels
    ) {

        archivedTripsContainer.removeAllViews();

        if (travels == null || travels.isEmpty()) {

            tvArchiveEmpty.setVisibility(View.VISIBLE);
            tvArchiveEmpty.setText("В архиве пока нет путешествий");

            return;
        }

        tvArchiveEmpty.setVisibility(View.GONE);

        LayoutInflater inflater = LayoutInflater.from(requireContext());

        for (final TravelListItemResponse travel : travels) {
            if (travel == null) {
                continue;
            }

            View item = inflater.inflate(
                    R.layout.item_profile_trip,
                    archivedTripsContainer,
                    false
            );

            TextView tvTitle = item.findViewById(R.id.tvTripTitle);
            TextView tvDates = item.findViewById(R.id.tvTripDates);
            TextView tvDuration = item.findViewById(R.id.tvTripDuration);
            TextView tvVisited = item.findViewById(R.id.tvVisitedPlaces);

            final String tripTitle = TripDetailFormat.textOr(
                    travel.getTitle(), getString(R.string.trip_detail_title_fallback));
            tvTitle.setText(tripTitle);

            if (travel.getId() != null) {
                final long travelId = travel.getId();
                item.setOnClickListener(v -> {
                    Bundle args = new Bundle();
                    args.putLong(TripDetailFragment.ARG_TRAVEL_ID, travelId);
                    args.putString(TripDetailFragment.ARG_TITLE, tripTitle);
                    NavHostFragment.findNavController(ProfileFragment.this)
                            .navigate(R.id.action_profileFragment_to_tripDetailFragment, args);
                });
            }

            if (travel.getStartDate() != null &&
                    travel.getEndDate() != null) {

                String dates =
                        travel.getStartDate().format(dateFormatter)
                                + " — "
                                + travel.getEndDate().format(dateFormatter);

                tvDates.setText(dates);
                tvDates.setVisibility(View.VISIBLE);
            } else {
                tvDates.setVisibility(View.GONE);
            }

            tvDuration.setText(
                    String.valueOf(travel.getDurationDays())
            );

            // Пока сервер не передаёт количество посещённых мест
            // в списке путешествий, скрываем этот показатель.
            if (tvVisited.getParent() instanceof View) {
                ((View) tvVisited.getParent()).setVisibility(View.GONE);
            }

            archivedTripsContainer.addView(item);
        }
    }


}