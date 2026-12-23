package com.byventure.app.ui.publication;

import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.NavController;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.byventure.app.R;
import com.byventure.app.data.remote.ApiCallback;
import com.byventure.app.data.remote.ApiError;
import com.byventure.app.data.remote.dto.request.CreatePublicationRequest;
import com.byventure.app.data.remote.dto.response.PublicationResponse;
import com.byventure.app.data.repository.FeedRepository;
import com.byventure.app.data.repository.ImageUploadRepository;
import com.byventure.app.databinding.FragmentPublishTravelBinding;
import com.byventure.app.ui.feed.FeedItems;
import com.byventure.app.ui.profile.ProfileFragment;

import java.util.ArrayList;
import java.util.List;

/** Экран создания публикации из выбранного архивированного путешествия. */
public class PublishTravelFragment extends Fragment {

    private static final String KEY_PHOTOS = "publish_selected_photos";
    private static final int MAX_PHOTOS = 20;

    private FragmentPublishTravelBinding binding;
    private FeedRepository feedRepository;
    private ImageUploadRepository imageUploadRepository;
    private PublishPhotoAdapter photoAdapter;
    private ActivityResultLauncher<String> pickPhotosLauncher;
    @Nullable
    private OnBackPressedCallback submittingBackCallback;

    private final ArrayList<Uri> selectedPhotos = new ArrayList<>();
    private final List<String> uploadedPhotoUrls = new ArrayList<>();
    private long travelId = -1L;
    @Nullable
    private String initialTitle;
    private boolean submitting = false;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        pickPhotosLauncher = registerForActivityResult(
                new ActivityResultContracts.GetMultipleContents(),
                this::onPhotosPicked
        );
        if (savedInstanceState != null) {
            ArrayList<Uri> restored = savedInstanceState.getParcelableArrayList(KEY_PHOTOS);
            if (restored != null) {
                selectedPhotos.clear();
                selectedPhotos.addAll(restored);
            }
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentPublishTravelBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        Bundle args = getArguments();
        travelId = args == null ? -1L : args.getLong(PublicationExtras.ARG_TRAVEL_ID, -1L);
        initialTitle = args == null ? null : args.getString(PublicationExtras.ARG_TITLE);

        feedRepository = new FeedRepository(requireContext());
        imageUploadRepository = new ImageUploadRepository(requireContext());

        if (binding.etPublicationTitle.getText() == null
                || binding.etPublicationTitle.getText().length() == 0) {
            binding.etPublicationTitle.setText(initialTitle == null ? "" : initialTitle);
        }

        photoAdapter = new PublishPhotoAdapter(selectedPhotos, new PublishPhotoAdapter.Listener() {
            @Override
            public void onAddPhoto() {
                if (submitting) {
                    return;
                }
                if (selectedPhotos.size() >= MAX_PHOTOS) {
                    Toast.makeText(requireContext(), R.string.publication_photo_limit,
                            Toast.LENGTH_SHORT).show();
                    return;
                }
                pickPhotosLauncher.launch("image/*");
            }

            @Override
            public void onRemovePhoto(int position) {
                if (submitting || photoAdapter == null) {
                    return;
                }
                uploadedPhotoUrls.clear();
                photoAdapter.removePhoto(position);
            }
        });
        binding.rvPublishPhotos.setLayoutManager(
                new LinearLayoutManager(requireContext(), LinearLayoutManager.HORIZONTAL, false));
        binding.rvPublishPhotos.setAdapter(photoAdapter);

        binding.btnClosePublish.setOnClickListener(v -> closeWithoutRequest());
        binding.btnFinishPublication.setOnClickListener(v -> submitPublication());

        submittingBackCallback = new OnBackPressedCallback(false) {
            @Override
            public void handleOnBackPressed() {
                // Пока запрос в полёте, не закрываем экран, чтобы не потерять результат.
            }
        };
        requireActivity().getOnBackPressedDispatcher()
                .addCallback(getViewLifecycleOwner(), submittingBackCallback);
    }

    private void onPhotosPicked(@Nullable List<Uri> uris) {
        if (uris == null || uris.isEmpty() || !isAdded() || photoAdapter == null) {
            return;
        }
        int remaining = MAX_PHOTOS - selectedPhotos.size();
        if (remaining <= 0) {
            Toast.makeText(requireContext(), R.string.publication_photo_limit,
                    Toast.LENGTH_SHORT).show();
            return;
        }
        List<Uri> accepted = new ArrayList<>();
        for (Uri uri : uris) {
            if (uri != null && accepted.size() < remaining) {
                accepted.add(uri);
            }
        }
        uploadedPhotoUrls.clear();
        photoAdapter.addPhotos(accepted);
        if (accepted.size() < uris.size()) {
            Toast.makeText(requireContext(), R.string.publication_photo_limit,
                    Toast.LENGTH_SHORT).show();
        }
    }

    /** Закрывает экран без создания публикации; во время отправки закрытие заблокировано. */
    private void closeWithoutRequest() {
        if (submitting) {
            return;
        }
        NavHostFragment.findNavController(this).popBackStack();
    }

    /** Проверяет поля, отправляет POST /publications и обрабатывает успех или ошибку. */
    private void submitPublication() {
        if (submitting || binding == null) {
            return;
        }

        String rawTitle = binding.etPublicationTitle.getText() == null
                ? ""
                : binding.etPublicationTitle.getText().toString();
        PublicationInputValidator.Error titleError =
                PublicationInputValidator.validateTitle(rawTitle);
        if (titleError != null) {
            binding.etPublicationTitle.setError(getString(
                    titleError == PublicationInputValidator.Error.TITLE_REQUIRED
                            ? R.string.publication_title_required
                            : R.string.publication_title_too_long));
            binding.etPublicationTitle.requestFocus();
            return;
        }
        String title = PublicationInputValidator.normalizeTitle(rawTitle);

        String rawCaption = binding.etPublicationCaption.getText() == null
                ? ""
                : binding.etPublicationCaption.getText().toString();
        if (PublicationInputValidator.validateCaption(rawCaption) != null) {
            binding.etPublicationCaption.setError(getString(R.string.publication_caption_too_long));
            binding.etPublicationCaption.requestFocus();
            return;
        }
        String description = PublicationInputValidator.normalizeDescription(rawCaption);

        if (travelId <= 0L) {
            Toast.makeText(requireContext(), R.string.publication_travel_error,
                    Toast.LENGTH_SHORT).show();
            return;
        }

        setSubmitting(true);

        if (!uploadedPhotoUrls.isEmpty() || selectedPhotos.isEmpty()) {
            createPublication(title, description, uploadedPhotoUrls);
            return;
        }

        imageUploadRepository.uploadImages(selectedPhotos, new ApiCallback<List<String>>() {
            @Override
            public void onSuccess(List<String> urls) {
                if (!isAdded() || binding == null) {
                    return;
                }
                uploadedPhotoUrls.clear();
                uploadedPhotoUrls.addAll(urls);
                createPublication(title, description, uploadedPhotoUrls);
            }

            @Override
            public void onError(ApiError error) {
                if (!isAdded() || binding == null) {
                    return;
                }
                setSubmitting(false);
                Toast.makeText(requireContext(), R.string.settings_photo_error,
                        Toast.LENGTH_LONG).show();
            }
        });
    }

    private void createPublication(String title, String description, List<String> photoUrls) {
        String coverUrl = photoUrls.isEmpty() ? null : photoUrls.get(0);
        List<String> photos = photoUrls.isEmpty() ? null : new ArrayList<>(photoUrls);
        CreatePublicationRequest request = new CreatePublicationRequest(
                travelId,
                title,
                description,
                coverUrl,
                photos
        );

        feedRepository.createPublication(request, new ApiCallback<PublicationResponse>() {
            @Override
            public void onSuccess(PublicationResponse data) {
                if (!isAdded() || binding == null) {
                    return;
                }
                Toast.makeText(requireContext(), R.string.publication_success,
                        Toast.LENGTH_SHORT).show();
                getParentFragmentManager().setFragmentResult(
                        ProfileFragment.REQUEST_PUBLICATIONS_REFRESH, new Bundle());
                navigateToProfile();
            }

            @Override
            public void onError(ApiError error) {
                if (!isAdded() || binding == null) {
                    return;
                }
                setSubmitting(false);
                Toast.makeText(requireContext(), R.string.publication_error,
                        Toast.LENGTH_LONG).show();
            }
        });
    }

    /** Блокирует кнопки и поля на время запроса, чтобы не создавать дубликаты. */
    private void setSubmitting(boolean value) {
        submitting = value;
        if (binding == null) {
            return;
        }
        binding.btnFinishPublication.setEnabled(!value);
        binding.btnFinishPublication.setText(value
                ? R.string.publication_finishing
                : R.string.publication_finish);
        binding.btnClosePublish.setEnabled(!value);
        binding.etPublicationTitle.setEnabled(!value);
        binding.etPublicationCaption.setEnabled(!value);
        if (submittingBackCallback != null) {
            submittingBackCallback.setEnabled(value);
        }
    }

    /** Возвращает пользователя в профиль, убирая экраны архива и создания публикации из стека. */
    private void navigateToProfile() {
        NavController navController = NavHostFragment.findNavController(this);
        if (!navController.popBackStack(R.id.profileFragment, false)) {
            navController.navigate(
                    R.id.profileFragment,
                    null,
                    new NavOptions.Builder()
                            .setPopUpTo(R.id.nav_graph, true)
                            .setLaunchSingleTop(true)
                            .build()
            );
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putParcelableArrayList(KEY_PHOTOS, new ArrayList<>(selectedPhotos));
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (binding != null) {
            binding.rvPublishPhotos.setAdapter(null);
        }
        photoAdapter = null;
        submittingBackCallback = null;
        binding = null;
    }
}
