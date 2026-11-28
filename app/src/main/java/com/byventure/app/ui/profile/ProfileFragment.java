package com.byventure.app.ui.profile;

import androidx.lifecycle.ViewModelProvider;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import com.byventure.app.R;

import com.google.android.material.button.MaterialButtonToggleGroup;

public class ProfileFragment extends Fragment {

    private ProfileViewModel viewModel;

    private MaterialButtonToggleGroup profileTabs;

    private View pagePublications;
    private View pageArchive;
    private View pageFavourites;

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

        // Находим элементы интерфейса
        profileTabs = view.findViewById(R.id.profileTabs);

        pagePublications = view.findViewById(R.id.pagePublications);
        pageArchive = view.findViewById(R.id.pageArchive);
        pageFavourites = view.findViewById(R.id.pageFavourites);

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
                break;

            case ProfileViewModel.TAB_FAVOURITES:
                pageFavourites.setVisibility(View.VISIBLE);

                if (profileTabs.getCheckedButtonId() != R.id.btnFavourites) {
                    profileTabs.check(R.id.btnFavourites);
                }
                break;
        }
    }
}
