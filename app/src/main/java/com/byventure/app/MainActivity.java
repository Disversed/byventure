package com.byventure.app;

import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;


import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.navigation.NavController;
import androidx.navigation.NavOptions;
import androidx.navigation.fragment.NavHostFragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.navigation.ui.NavigationUI;

import com.byventure.app.data.remote.ApiClient;
import com.byventure.app.data.remote.SessionManager;
import com.byventure.app.databinding.ActivityMainBinding;
import com.byventure.app.ui.trip.model.TripViewModel;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

public class MainActivity extends AppCompatActivity {

    private static final int REQ_LOCAL_NETWORK = 1001;
    private static final String PERMISSION_ACCESS_LOCAL_NETWORK =
            "android.permission.ACCESS_LOCAL_NETWORK";

    private ActivityMainBinding binding;
    private NavController navController;


    // Экраны, на которых скрыты нижнее меню и верхняя панель
    private final Set<Integer> hideBarsOn = new HashSet<>(Arrays.asList(
            R.id.authFragment,
            R.id.registerFragment,
            R.id.passwordFragment,
            R.id.publishTravelFragment
    ));

    // Экраны, где скрыто только нижнее меню
    private final Set<Integer> hideBottomBarOn = new HashSet<>(Arrays.asList(
            R.id.newTripBudgetFragment,
            R.id.newTripTicketsAndBooksFragment,
            R.id.tripDetailFragment,
            R.id.categoryExpensesFragment,
            R.id.newTripEventsFragment,
            R.id.newTripSummaryFragment,
            R.id.publicationDetailFragment,
            R.id.archiveTripDetailFragment,
            R.id.settingsFragment
    ));

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // Android 17 требует явного разрешения на доступ к локальной сети.
        // Без него запросы к серверу разработки (http://10.0.2.2:8080) не проходят.
        requestLocalNetworkPermission();

        // обработка клавиатуры (то что снизу поднимется)
        ViewCompat.setOnApplyWindowInsetsListener(binding.getRoot(), (v, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            Insets ime = insets.getInsets(WindowInsetsCompat.Type.ime());

            // большее из двух: навигационная панель или клавиатура
            v.setPadding(bars.left, bars.top, bars.right, Math.max(bars.bottom, ime.bottom));
            return WindowInsetsCompat.CONSUMED;
        });


        // нижнее меню
        NavHostFragment navHostFragment = (NavHostFragment) getSupportFragmentManager()
                .findFragmentById(R.id.navHostFragment);
        if (navHostFragment != null) {
            navController = navHostFragment.getNavController();
        }
        BottomNavigationView bottomNavigationView = binding.navBottomMenu;
        NavigationUI.setupWithNavController(bottomNavigationView, navController);

        // скрытие обоих меню (верх и низ)
        navController.addOnDestinationChangedListener((controller, destination, arguments) -> {
            int visibility = hideBarsOn.contains(destination.getId()) ? View.GONE : View.VISIBLE;
            bottomNavigationView.setVisibility(visibility);
            binding.topBar.getRoot().setVisibility(visibility);
        });


        // Верхнее меню
        MaterialToolbar toolbar = binding.topBar.getRoot();
        // стрелка «назад» работает как системная кнопка
        toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());

        toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.action_right_icon) {
                navController.navigate(R.id.settingsFragment);
                return true;
            }
            return false;
        });

        navController.addOnDestinationChangedListener((controller, destination, arguments) -> {
            int id = destination.getId();
            boolean hideAll = hideBarsOn.contains(id);
            boolean hideBottom = hideAll || hideBottomBarOn.contains(id);

            bottomNavigationView.setVisibility(hideBottom ? View.GONE : View.VISIBLE);
            toolbar.setVisibility(hideAll ? View.GONE : View.VISIBLE);

            // «верхнеуровневый» экран = есть в нижнем меню или явно указан в списке.
            // mainFragment — будущий экран «текущее путешествие» внутри вкладки «Маршруты».
            boolean topLevel = bottomNavigationView.getMenu().findItem(id) != null
                    || id == R.id.mainFragment;
            if (topLevel) {
                toolbar.setNavigationIcon(null);
            } else {
                toolbar.setNavigationIcon(R.drawable.ic_arrow_back);
            }

            MenuItem settings = toolbar.getMenu().findItem(R.id.action_right_icon);
            if (settings != null) settings.setVisible(topLevel);

            // заголовок из android:label в nav_graph
            CharSequence label = destination.getLabel();
            if (label != null) {
                binding.topBar.tvToolbarTitle.setText(label);
            }
        });

        // ---- Логика авторизации ----
        // Если токен уже сохранён, приложение сразу открывает «Маршруты».
        // Если токена нет — показываем экран входа.
        // Любой ответ 401 на защищённый запрос очищает сессию и возвращает сюда.
        SessionManager sessionManager = ApiClient.get(this).sessionManager();
        sessionManager.getUnauthorizedEvent().observe(this, unauthorized -> {
            if (Boolean.TRUE.equals(unauthorized)) {
                sessionManager.consumeUnauthorized();
                // Не оставляем данные прошлого пользователя в Activity-scoped ViewModel.
                new ViewModelProvider(MainActivity.this).get(TripViewModel.class).resetState();
                showAuthScreen();
            }
        });

        if (savedInstanceState == null && !sessionManager.hasToken()) {
            showAuthScreen();
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        // Результат не требует отдельной обработки: если доступ запрещён,
        // сетевые запросы покажут понятную ошибку «Нет соединения с сервером».
    }

    /** Запрашивает доступ к локальной сети на Android 17+. */
    private void requestLocalNetworkPermission() {
        if (Build.VERSION.SDK_INT < 37) return;
        if (ContextCompat.checkSelfPermission(this, PERMISSION_ACCESS_LOCAL_NETWORK)
                == PackageManager.PERMISSION_GRANTED) {
            return;
        }
        ActivityCompat.requestPermissions(
                this,
                new String[]{PERMISSION_ACCESS_LOCAL_NETWORK},
                REQ_LOCAL_NETWORK
        );
    }

    /** Открывает экран входа, полностью очищая текущий стек навигации. */
    private void showAuthScreen() {
        if (navController == null) return;
        if (navController.getCurrentDestination() != null
                && navController.getCurrentDestination().getId() == R.id.authFragment) {
            return;
        }
        navController.navigate(
                R.id.authFragment,
                null,
                new NavOptions.Builder()
                        .setPopUpTo(R.id.nav_graph, true)
                        .setLaunchSingleTop(true)
                        .build()
        );
    }
}