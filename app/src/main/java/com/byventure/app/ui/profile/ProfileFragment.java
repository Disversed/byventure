package com.byventure.app.ui.profile;


import androidx.lifecycle.ViewModelProvider;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.fragment.NavHostFragment;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.StaggeredGridLayoutManager;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.byventure.app.R;
import com.byventure.app.data.remote.ApiCallback;
import com.byventure.app.data.remote.ApiClient;
import com.byventure.app.data.remote.ApiError;
import com.byventure.app.data.remote.SessionManager;
import com.byventure.app.data.remote.dto.response.PublicationResponse;
import com.byventure.app.data.remote.dto.response.TravelListItemResponse;
import com.byventure.app.data.remote.dto.response.UserResponse;
import com.byventure.app.data.repository.ArchiveRepository;
import com.byventure.app.data.repository.FavouritesRepository;
import com.byventure.app.data.repository.FeedRepository;
import com.byventure.app.ui.feed.FeedAdapter;
import com.byventure.app.ui.feed.FeedItems;
import com.byventure.app.ui.publication.PublicationExtras;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Экран профиля пользователя с тремя вкладками: публикации, архив и избранное.
 * Здесь загружаются данные с сервера, отображаются состояния загрузки/ошибки/пустоты
 * и выполняются действия над публикациями и избранным.
 */
public class ProfileFragment extends Fragment {

    /** Ключ FragmentResult для обновления вкладки публикаций после успешного публикования. */
    public static final String REQUEST_PUBLICATIONS_REFRESH = "profile_publications_refresh";

    private ProfileViewModel viewModel;

    private MaterialButtonToggleGroup profileTabs;

    private View pagePublications;
    private View pageArchive;
    private View pageFavourites;

    private TextView tvUsername;
    private TextView tvPublicationCount;

    private FeedRepository feedRepository;
    private ProfilePublicationAdapter publicationsAdapter;
    private RecyclerView rvPublications;
    private SwipeRefreshLayout swipeRefreshPublications;
    private View publicationsStateContainer;
    private ProgressBar progressPublications;
    private TextView tvPublicationsState;
    private MaterialButton btnPublicationsRetry;
    private final List<PublicationResponse> ownPublications = new ArrayList<>();
    private final Set<Long> deletingPublicationIds = new HashSet<>();
    private boolean publicationsLoading = false;
    private boolean publicationsLoaded = false;
    private String publicationsError = null;


    private ArchiveRepository archiveRepository;
    private LinearLayout archivedTripsContainer;
    private TextView tvArchiveEmpty;

    private boolean archiveLoading = false;

    private FavouritesRepository favouritesRepository;
    private FeedAdapter favouritesAdapter;
    private RecyclerView rvFavourites;
    private SwipeRefreshLayout swipeRefreshFavourites;
    private View favouritesStateContainer;
    private ProgressBar progressFavourites;
    private TextView tvFavouritesState;
    private MaterialButton btnFavouritesRetry;
    private final List<PublicationResponse> favouritePublications = new ArrayList<>();
    private boolean favouritesLoading = false;
    private boolean favouritesLoaded = false;
    private String favouritesError = null;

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

        archiveRepository = new ArchiveRepository(requireContext());
        feedRepository = new FeedRepository(requireContext());

        // Находим элементы интерфейса
        profileTabs = view.findViewById(R.id.profileTabs);

        pagePublications = view.findViewById(R.id.pagePublications);
        pageArchive = view.findViewById(R.id.pageArchive);
        pageFavourites = view.findViewById(R.id.pageFavourites);

        tvUsername = view.findViewById(R.id.tvUsername);
        tvPublicationCount = view.findViewById(R.id.tvPublicationCount);

        archivedTripsContainer = pageArchive.findViewById(R.id.archivedTripsContainer);
        tvArchiveEmpty = pageArchive.findViewById(R.id.tvArchiveEmpty);

        setupProfileHeader();
        setupPublications();
        setupFavourites();

        getParentFragmentManager().setFragmentResultListener(
                REQUEST_PUBLICATIONS_REFRESH,
                getViewLifecycleOwner(),
                (requestKey, result) -> {
                    viewModel.selectTab(ProfileViewModel.TAB_PUBLICATIONS);
                    loadPublications(true);
                }
        );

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






    @Override
    public void onResume() {
        super.onResume();
        // При возврате на экран обновляем данные активной вкладки.
        if (viewModel == null || viewModel.getSelectedTab().getValue() == null) {
            return;
        }
        int tab = viewModel.getSelectedTab().getValue();
        if (tab == ProfileViewModel.TAB_PUBLICATIONS) {
            loadPublications(true);
        } else if (tab == ProfileViewModel.TAB_FAVOURITES) {
            loadFavourites();
        }
    }

    /** Подставляет имя зарегистрированного пользователя и начальный счётчик публикаций. */
    private void setupProfileHeader() {
        SessionManager sessionManager = ApiClient.get(requireContext()).sessionManager();
        UserResponse user = sessionManager.getUser();
        if (tvUsername != null && user != null && user.getUsername() != null
                && !user.getUsername().trim().isEmpty()) {
            tvUsername.setText(user.getUsername().trim());
        }
        if (tvPublicationCount != null) {
            tvPublicationCount.setText("0");
        }
    }

    /** Настраивает RecyclerView, свайп-обновление и кнопку повтора вкладки «Публикации». */
    private void setupPublications() {
        rvPublications = pagePublications.findViewById(R.id.rvPublications);
        swipeRefreshPublications = pagePublications.findViewById(R.id.swipeRefreshPublications);
        publicationsStateContainer = pagePublications.findViewById(R.id.publicationsStateContainer);
        progressPublications = pagePublications.findViewById(R.id.progressPublications);
        tvPublicationsState = pagePublications.findViewById(R.id.tvPublicationsState);
        btnPublicationsRetry = pagePublications.findViewById(R.id.btnPublicationsRetry);

        rvPublications.setLayoutManager(new StaggeredGridLayoutManager(
                2, StaggeredGridLayoutManager.VERTICAL));

        publicationsAdapter = new ProfilePublicationAdapter(
                this::openPublicationDetails,
                this::deletePublication
        );
        rvPublications.setAdapter(publicationsAdapter);

        swipeRefreshPublications.setColorSchemeResources(R.color.main);
        swipeRefreshPublications.setOnRefreshListener(() -> {
            if (publicationsLoading) {
                swipeRefreshPublications.setRefreshing(false);
                return;
            }
            loadPublications(true);
        });

        btnPublicationsRetry.setOnClickListener(v -> loadPublications(true));
        renderPublicationsState(ownPublications.isEmpty());
    }

    /** Загружает публикации только текущего пользователя; force обновляет список принудительно. */
    private void loadPublications(boolean force) {
        if (publicationsLoading) {
            if (swipeRefreshPublications != null) {
                swipeRefreshPublications.setRefreshing(false);
            }
            return;
        }
        if (publicationsLoaded && !force) {
            if (swipeRefreshPublications != null) {
                swipeRefreshPublications.setRefreshing(false);
            }
            return;
        }

        Long userId = currentUserId();
        if (userId == null) {
            publicationsLoading = false;
            publicationsLoaded = true;
            publicationsError = getString(R.string.favourites_user_error);
            renderPublicationsState(ownPublications.isEmpty());
            return;
        }

        publicationsLoading = true;
        publicationsError = null;
        renderPublicationsState(ownPublications.isEmpty());

        feedRepository.loadUserPublications(userId,
                new ApiCallback<List<PublicationResponse>>() {
                    @Override
                    public void onSuccess(List<PublicationResponse> publications) {
                        publicationsLoading = false;
                        if (!isAdded() || getView() == null) {
                            return;
                        }
                        if (swipeRefreshPublications != null) {
                            swipeRefreshPublications.setRefreshing(false);
                        }
                        ownPublications.clear();
                        if (publications != null) {
                            for (PublicationResponse publication : publications) {
                                if (publication == null || publication.getId() == null) {
                                    continue;
                                }
                                Long ownerId = publication.getUserId();
                                if (ownerId != null && !ownerId.equals(userId)) {
                                    continue;
                                }
                                ownPublications.add(publication);
                            }
                        }
                        publicationsLoaded = true;
                        publicationsError = null;
                        renderPublications();
                    }

                    @Override
                    public void onError(ApiError error) {
                        publicationsLoading = false;
                        if (!isAdded() || getView() == null) {
                            return;
                        }
                        if (swipeRefreshPublications != null) {
                            swipeRefreshPublications.setRefreshing(false);
                        }
                        String message = FeedItems.errorMessage(
                                requireContext(),
                                error,
                                getString(R.string.publications_error)
                        );
                        if (ownPublications.isEmpty()) {
                            publicationsLoaded = true;
                            publicationsError = message;
                            renderPublicationsState(true);
                        } else {
                            Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
                        }
                    }
                }
        );
    }

    /** Передаёт список публикаций адаптеру и обновляет счётчик в шапке профиля. */
    private void renderPublications() {
        if (publicationsAdapter != null) {
            publicationsAdapter.setItems(ownPublications);
        }
        if (tvPublicationCount != null) {
            tvPublicationCount.setText(String.valueOf(ownPublications.size()));
        }
        renderPublicationsState(ownPublications.isEmpty());
    }

    /** Показывает загрузку, ошибку или пустое состояние, если список публикаций пуст. */
    private void renderPublicationsState(boolean listEmpty) {
        if (publicationsStateContainer == null || !isAdded() || getView() == null) {
            return;
        }
        if (!listEmpty) {
            publicationsStateContainer.setVisibility(View.GONE);
            return;
        }

        publicationsStateContainer.setVisibility(View.VISIBLE);
        if (publicationsLoading) {
            progressPublications.setVisibility(View.VISIBLE);
            tvPublicationsState.setTextColor(ContextCompat.getColor(
                    requireContext(), R.color.secondary_text));
            tvPublicationsState.setText(R.string.publications_loading);
            btnPublicationsRetry.setVisibility(View.GONE);
        } else if (publicationsError != null) {
            progressPublications.setVisibility(View.GONE);
            tvPublicationsState.setTextColor(ContextCompat.getColor(
                    requireContext(), R.color.error));
            tvPublicationsState.setText(publicationsError);
            btnPublicationsRetry.setVisibility(View.VISIBLE);
        } else if (publicationsLoaded) {
            progressPublications.setVisibility(View.GONE);
            tvPublicationsState.setTextColor(ContextCompat.getColor(
                    requireContext(), R.color.secondary_text));
            tvPublicationsState.setText(R.string.publications_empty);
            btnPublicationsRetry.setVisibility(View.GONE);
        } else {
            progressPublications.setVisibility(View.VISIBLE);
            tvPublicationsState.setTextColor(ContextCompat.getColor(
                    requireContext(), R.color.secondary_text));
            tvPublicationsState.setText(R.string.publications_loading);
            btnPublicationsRetry.setVisibility(View.GONE);
        }
    }

    /** Открывает экран выбранной публикации, передавая связанные с ней travelId и текст. */
    private void openPublicationDetails(PublicationResponse publication) {
        if (publication == null || publication.getTravelId() == null
                || publication.getTravelId() <= 0L) {
            return;
        }
        Bundle args = new Bundle();
        args.putLong(PublicationExtras.ARG_TRAVEL_ID, publication.getTravelId());
        if (publication.getId() != null) {
            args.putLong(PublicationExtras.ARG_PUBLICATION_ID, publication.getId());
        }
        args.putString(PublicationExtras.ARG_TITLE, publication.getTitle());
        args.putString(PublicationExtras.ARG_DESCRIPTION, publication.getDescription());
        NavHostFragment.findNavController(ProfileFragment.this)
                .navigate(R.id.action_profileFragment_to_publicationDetailFragment, args);
    }

    /** Удаляет публикацию на сервере и убирает её из списка, не затрагивая исходное путешествие. */
    private void deletePublication(PublicationResponse publication) {
        if (publication == null || publication.getId() == null
                || publication.getId() <= 0L || publicationsAdapter == null) {
            return;
        }
        final long publicationId = publication.getId();
        if (deletingPublicationIds.contains(publicationId)) {
            return;
        }
        deletingPublicationIds.add(publicationId);
        publicationsAdapter.setDeleting(publicationId, true);

        feedRepository.deletePublication(publicationId, new ApiCallback<Void>() {
            @Override
            public void onSuccess(Void data) {
                deletingPublicationIds.remove(publicationId);
                if (!isAdded() || getView() == null) {
                    return;
                }
                if (favouritesRepository != null) {
                    favouritesRepository.removePublicationId(publicationId);
                }
                for (int i = ownPublications.size() - 1; i >= 0; i--) {
                    PublicationResponse item = ownPublications.get(i);
                    if (item != null && item.getId() != null
                            && item.getId() == publicationId) {
                        ownPublications.remove(i);
                    }
                }
                renderPublications();
                Toast.makeText(requireContext(), R.string.publications_deleted,
                        Toast.LENGTH_SHORT).show();
            }

            @Override
            public void onError(ApiError error) {
                deletingPublicationIds.remove(publicationId);
                if (!isAdded() || getView() == null) {
                    return;
                }
                if (publicationsAdapter != null) {
                    publicationsAdapter.setDeleting(publicationId, false);
                }
                String message = FeedItems.errorMessage(
                        requireContext(),
                        error,
                        getString(R.string.publications_delete_error)
                );
                Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
            }
        });
    }

    /** Настраивает вкладку «Избранное» и подписывается на обновления кэша избранного. */
    private void setupFavourites() {
        favouritesRepository = FavouritesRepository.get(requireContext());

        rvFavourites = pageFavourites.findViewById(R.id.rvFavourites);
        swipeRefreshFavourites = pageFavourites.findViewById(R.id.swipeRefreshFavourites);
        favouritesStateContainer = pageFavourites.findViewById(R.id.favouritesStateContainer);
        progressFavourites = pageFavourites.findViewById(R.id.progressFavourites);
        tvFavouritesState = pageFavourites.findViewById(R.id.tvFavouritesState);
        btnFavouritesRetry = pageFavourites.findViewById(R.id.btnFavouritesRetry);

        rvFavourites.setLayoutManager(new StaggeredGridLayoutManager(
                2, StaggeredGridLayoutManager.VERTICAL));

        favouritesAdapter = new FeedAdapter(
                null,
                this::openFavouriteDetails,
                this::removeFavourite
        );
        rvFavourites.setAdapter(favouritesAdapter);

        swipeRefreshFavourites.setColorSchemeResources(R.color.main);
        swipeRefreshFavourites.setOnRefreshListener(() -> {
            if (favouritesLoading) {
                swipeRefreshFavourites.setRefreshing(false);
                return;
            }
            loadFavourites();
        });

        btnFavouritesRetry.setOnClickListener(v -> loadFavourites());

        favouritesRepository.getFavouriteIds().observe(
                getViewLifecycleOwner(),
                this::renderFavourites
        );
    }

    /** Возвращает id авторизованного пользователя из локальной сессии или null. */
    @Nullable
    private Long currentUserId() {
        SessionManager sessionManager =
                ApiClient.get(requireContext()).sessionManager();
        UserResponse user = sessionManager.getUser();
        return user == null ? null : user.getId();
    }

    /** Загружает список публикаций из избранного текущего пользователя с сервера. */
    private void loadFavourites() {
        if (favouritesLoading) {
            if (swipeRefreshFavourites != null) {
                swipeRefreshFavourites.setRefreshing(false);
            }
            return;
        }

        Long userId = currentUserId();
        if (userId == null) {
            favouritesLoaded = true;
            favouritesError = getString(R.string.favourites_user_error);
            renderFavourites(favouritesRepository.currentIds());
            return;
        }

        favouritesLoading = true;
        favouritesError = null;
        renderFavourites(favouritesRepository.currentIds());

        favouritesRepository.loadFavouritePublications(
                userId,
                new ApiCallback<List<PublicationResponse>>() {
                    @Override
                    public void onSuccess(List<PublicationResponse> publications) {
                        favouritesLoading = false;
                        if (!isAdded() || getView() == null) {
                            return;
                        }
                        if (swipeRefreshFavourites != null) {
                            swipeRefreshFavourites.setRefreshing(false);
                        }
                        favouritePublications.clear();
                        if (publications != null) {
                            for (PublicationResponse publication : publications) {
                                if (publication != null) {
                                    favouritePublications.add(publication);
                                }
                            }
                        }
                        favouritesLoaded = true;
                        favouritesError = null;
                        renderFavourites(favouritesRepository.currentIds());
                    }

                    @Override
                    public void onError(ApiError error) {
                        favouritesLoading = false;
                        if (!isAdded() || getView() == null) {
                            return;
                        }
                        if (swipeRefreshFavourites != null) {
                            swipeRefreshFavourites.setRefreshing(false);
                        }
                        String message = FeedItems.errorMessage(
                                requireContext(),
                                error,
                                getString(R.string.favourites_error)
                        );
                        if (favouritePublications.isEmpty()) {
                            favouritesLoaded = true;
                            favouritesError = message;
                            renderFavourites(favouritesRepository.currentIds());
                        } else {
                            Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
                        }
                    }
                }
        );
    }

    /** Оставляет в списке только публикации, которые всё ещё находятся в избранном. */
    private void renderFavourites(@Nullable Set<Long> favouriteIds) {
        if (rvFavourites == null || favouritesAdapter == null) {
            return;
        }
        Set<Long> ids = favouriteIds == null
                ? Collections.emptySet()
                : favouriteIds;

        List<FeedAdapter.TravelItem> items = new ArrayList<>();
        for (PublicationResponse publication : favouritePublications) {
            if (publication == null || publication.getId() == null) {
                continue;
            }
            if (!ids.contains(publication.getId())) {
                continue;
            }
            FeedAdapter.TravelItem item = FeedItems.fromPublication(publication);
            if (item != null) {
                items.add(item);
            }
        }

        favouritesAdapter.setItems(items);
        favouritesAdapter.setFavouriteIds(ids);
        renderFavouritesState(items.isEmpty());
    }

    /** Показывает состояние загрузки, ошибки или пустоты для вкладки «Избранное». */
    private void renderFavouritesState(boolean listEmpty) {
        if (favouritesStateContainer == null || !isAdded() || getView() == null) {
            return;
        }
        if (!listEmpty) {
            favouritesStateContainer.setVisibility(View.GONE);
            return;
        }

        favouritesStateContainer.setVisibility(View.VISIBLE);

        if (favouritesLoading) {
            progressFavourites.setVisibility(View.VISIBLE);
            tvFavouritesState.setTextColor(ContextCompat.getColor(
                    requireContext(), R.color.secondary_text));
            tvFavouritesState.setText(R.string.favourites_loading);
            btnFavouritesRetry.setVisibility(View.GONE);
        } else if (favouritesError != null) {
            progressFavourites.setVisibility(View.GONE);
            tvFavouritesState.setTextColor(ContextCompat.getColor(
                    requireContext(), R.color.error));
            tvFavouritesState.setText(favouritesError);
            btnFavouritesRetry.setVisibility(View.VISIBLE);
        } else if (favouritesLoaded) {
            progressFavourites.setVisibility(View.GONE);
            tvFavouritesState.setTextColor(ContextCompat.getColor(
                    requireContext(), R.color.secondary_text));
            tvFavouritesState.setText(R.string.favourites_empty);
            btnFavouritesRetry.setVisibility(View.GONE);
        } else {
            progressFavourites.setVisibility(View.VISIBLE);
            tvFavouritesState.setTextColor(ContextCompat.getColor(
                    requireContext(), R.color.secondary_text));
            tvFavouritesState.setText(R.string.favourites_loading);
            btnFavouritesRetry.setVisibility(View.GONE);
        }
    }

    /** Открывает экран публикации, выбранной из избранного. */
    private void openFavouriteDetails(FeedAdapter.TravelItem travel) {
        if (travel == null || travel.getTravelId() <= 0L) {
            return;
        }
        Bundle args = new Bundle();
        args.putLong(PublicationExtras.ARG_TRAVEL_ID, travel.getTravelId());
        args.putLong(PublicationExtras.ARG_PUBLICATION_ID, travel.getPublicationId());
        args.putString(PublicationExtras.ARG_TITLE, travel.getTitle());
        args.putString(PublicationExtras.ARG_DESCRIPTION, travel.getDescription());
        NavHostFragment.findNavController(ProfileFragment.this)
                .navigate(R.id.action_profileFragment_to_publicationDetailFragment, args);
    }

    /** Переключает избранное для карточки в профиле и показывает ошибку, если сервер отклонил запрос. */
    private void removeFavourite(FeedAdapter.TravelItem travel) {
        if (travel == null || favouritesRepository == null) {
            return;
        }
        favouritesRepository.toggleFavourite(
                currentUserId(),
                travel.getPublicationId(),
                new ApiCallback<Boolean>() {
                    @Override
                    public void onSuccess(Boolean data) {
                    }

                    @Override
                    public void onError(ApiError error) {
                        if (!isAdded() || getView() == null) {
                            return;
                        }
                        String message = FeedItems.errorMessage(
                                requireContext(),
                                error,
                                getString(R.string.feed_favourite_error)
                        );
                        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
                    }
                }
        );
    }

    /** Показывает выбранную вкладку профиля и запускает загрузку её данных. */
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
                loadPublications(true);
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
                loadFavourites();
                break;
        }
    }


    /** Загружает архив пользователя и автоматически архивирует завершённые поездки. */
    private void loadArchivedTrpis(){
        if (archiveLoading){
            return;
        }

        archiveLoading = true;

        tvArchiveEmpty.setVisibility(View.VISIBLE);
        tvArchiveEmpty.setText(R.string.archive_loading);
        archivedTripsContainer.removeAllViews();

        // Получаем ID авторизованного пользователя.
        SessionManager sessionManager =
                ApiClient.get(requireContext()).sessionManager();

        UserResponse user = sessionManager.getUser();

        if (user == null || user.getId() == null) {

            archiveLoading = false;

            tvArchiveEmpty.setText(R.string.favourites_user_error);

            return;
        }

        // Запускаем автоматическую архивацию.
        archiveRepository.loadArchivedTravels(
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
                            message = getString(R.string.archive_error);
                        }

                        tvArchiveEmpty.setVisibility(View.VISIBLE);
                        tvArchiveEmpty.setText(message);
                    }
                }
        );
    }

    /**
     * Создаёт карточки архивных путешествий с датами, длительностью
     * и переходом на экран подробностей архивной поездки.
     */
    private void displayArchivedTrips(
            List<TravelListItemResponse> travels
    ) {

        archivedTripsContainer.removeAllViews();

        if (travels == null || travels.isEmpty()) {

            tvArchiveEmpty.setVisibility(View.VISIBLE);
            tvArchiveEmpty.setText(R.string.archive_empty);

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

            final String tripTitle = travel.getTitle() == null
                    || travel.getTitle().trim().isEmpty()
                    ? getString(R.string.profile_trip_fallback)
                    : travel.getTitle().trim();
            tvTitle.setText(tripTitle);

            if (travel.getId() != null) {
                final long travelId = travel.getId();
                item.setOnClickListener(v -> {
                    Bundle args = new Bundle();
                    args.putLong(PublicationExtras.ARG_TRAVEL_ID, travelId);
                    args.putString(PublicationExtras.ARG_TITLE, tripTitle);
                    NavHostFragment.findNavController(ProfileFragment.this)
                            .navigate(R.id.action_profileFragment_to_archiveTripDetailFragment, args);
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