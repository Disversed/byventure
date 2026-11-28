
package com.byventure.app.ui.feed;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

public class FeedViewModel extends ViewModel {

    private final MutableLiveData<FeedAdapter.TravelItem> selectedTravel =
            new MutableLiveData<>(null);

    public LiveData<FeedAdapter.TravelItem> getSelectedTravel() {
        return selectedTravel;
    }

    public void selectTravel(FeedAdapter.TravelItem travel) {
        selectedTravel.setValue(travel);
    }

    public void closeTravel() {
        selectedTravel.setValue(null);
    }
}
