package com.byventure.app.data.repository;

import android.content.Context;

import com.byventure.app.data.remote.ApiCallback;
import com.byventure.app.data.remote.ApiCalls;
import com.byventure.app.data.remote.ApiClient;
import com.byventure.app.data.remote.api.ByVentureApi;
import com.byventure.app.data.remote.dto.request.UpdateProfileRequest;
import com.byventure.app.data.remote.dto.response.UserResponse;

public final class ProfileRepository {

    private final ByVentureApi api;

    public ProfileRepository(Context context) {
        api = ApiClient.get(context).api();
    }

    public void updateProfile(String displayName, String avatarUrl,
                              ApiCallback<UserResponse> callback) {
        ApiCalls.enqueue(api.updateProfile(new UpdateProfileRequest(displayName, avatarUrl)), callback);
    }
}
