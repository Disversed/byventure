package com.byventure.app.ui.profile;

import androidx.lifecycle.ViewModel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

public class ProfileViewModel extends ViewModel {

    // Идентификаторы вкладок
    public static final int TAB_PUBLICATIONS = 0;
    public static final int TAB_ARCHIVE = 1;
    public static final int TAB_FAVOURITES = 2;

    // По умолчанию открыты публикации
    private final MutableLiveData<Integer> selectedTab =
            new MutableLiveData<>(TAB_PUBLICATIONS);

    public LiveData<Integer> getSelectedTab() {
        return selectedTab;
    }

    public void selectTab(int tab) {
        selectedTab.setValue(tab);
    }
}
