package com.byventure.app.ui.profile;

import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;

import com.byventure.app.R;
import com.byventure.app.data.remote.ApiCallback;
import com.byventure.app.data.remote.ApiClient;
import com.byventure.app.data.remote.ApiError;
import com.byventure.app.data.remote.SessionManager;
import com.byventure.app.data.remote.dto.response.UserResponse;
import com.byventure.app.data.repository.ImageUploadRepository;
import com.byventure.app.data.repository.ProfileRepository;
import com.byventure.app.databinding.FragmentSettingsBinding;
import com.byventure.app.ui.common.RemoteImageLoader;

public class SettingsFragment extends Fragment {

    private FragmentSettingsBinding binding;
    private ImageUploadRepository imageUploadRepository;
    private ProfileRepository profileRepository;
    private SessionManager sessionManager;
    private ActivityResultLauncher<String> pickImageLauncher;

    private String currentDisplayName;
    private String currentAvatarUrl;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        pickImageLauncher = registerForActivityResult(
                new ActivityResultContracts.GetContent(),
                this::onImagePicked
        );
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentSettingsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        imageUploadRepository = new ImageUploadRepository(requireContext());
        profileRepository = new ProfileRepository(requireContext());
        sessionManager = ApiClient.get(requireContext()).sessionManager();

        UserResponse user = sessionManager.getUser();
        currentDisplayName = user.getDisplayName();
        currentAvatarUrl = user.getAvatarUrl();

        binding.etSettingsUsername.setText(currentDisplayName);
        RemoteImageLoader.bind(binding.ivSettingsAvatar, currentAvatarUrl);

        binding.ivSettingsAvatar.setOnClickListener(v -> pickImageLauncher.launch("image/*"));
        binding.btnChangePhoto.setOnClickListener(v -> pickImageLauncher.launch("image/*"));
        binding.btnSaveName.setOnClickListener(v -> {
            currentDisplayName = binding.etSettingsUsername.getText().toString().trim();
            saveProfile(currentDisplayName, currentAvatarUrl);
        });
        binding.btnLogout.setOnClickListener(v -> logout());
    }

    private void onImagePicked(Uri uri) {
        if (uri == null) {
            return;
        }
        binding.ivSettingsAvatar.setImageURI(uri);
        imageUploadRepository.uploadImage(uri, new ApiCallback<String>() {
            @Override
            public void onSuccess(String url) {
                saveProfile(currentDisplayName, url);
            }

            @Override
            public void onError(ApiError error) {
                RemoteImageLoader.bind(binding.ivSettingsAvatar, currentAvatarUrl);
                Toast.makeText(requireContext(), R.string.settings_photo_error,
                        Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void saveProfile(String displayName, String avatarUrl) {
        profileRepository.updateProfile(displayName, avatarUrl, new ApiCallback<UserResponse>() {
            @Override
            public void onSuccess(UserResponse data) {
                currentDisplayName = data.getDisplayName();
                currentAvatarUrl = data.getAvatarUrl();
                sessionManager.updateProfile(currentDisplayName, currentAvatarUrl);
                RemoteImageLoader.bind(binding.ivSettingsAvatar, currentAvatarUrl);
                binding.etSettingsUsername.setText(currentDisplayName);
                Toast.makeText(requireContext(), R.string.settings_saved,
                        Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onError(ApiError error) {
                Toast.makeText(requireContext(), R.string.settings_error,
                        Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void logout() {
        sessionManager.clear();
        NavHostFragment.findNavController(this).navigate(
                R.id.authFragment,
                null,
                new NavOptions.Builder()
                        .setPopUpTo(R.id.nav_graph, true)
                        .setLaunchSingleTop(true)
                        .build()
        );
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
