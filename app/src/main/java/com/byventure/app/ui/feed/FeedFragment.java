
package com.byventure.app.ui.feed;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.StaggeredGridLayoutManager;

import com.byventure.app.R;

import java.util.ArrayList;
import java.util.List;

public class FeedFragment extends Fragment {

    private FeedViewModel viewModel;

    private View feedListScreen;
    private View travelDetailScreen;

    private TextView tvDetailCity;
    private TextView tvDetailTitle;
    private TextView tvDetailDescription;

    public static FeedFragment newInstance() {
        return new FeedFragment();
    }

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {
        return inflater.inflate(
                R.layout.fragment_feed,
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

        viewModel = new ViewModelProvider(this)
                .get(FeedViewModel.class);

        // Находим экраны
        feedListScreen = view.findViewById(R.id.feedListScreen);
        travelDetailScreen = view.findViewById(R.id.travelDetailScreen);

        // Находим элементы экрана путешествия
        tvDetailCity = view.findViewById(R.id.tvDetailCity);
        tvDetailTitle = view.findViewById(R.id.tvDetailTitle);
        tvDetailDescription = view.findViewById(R.id.tvDetailDescription);

        // Настраиваем ленту
        setupFeed(view);

        // Кнопка возврата к ленте
        View btnBack = view.findViewById(R.id.btnBack);

        btnBack.setOnClickListener(v ->
                viewModel.closeTravel()
        );

        // Следим за выбранным путешествием
        viewModel.getSelectedTravel().observe(
                getViewLifecycleOwner(),
                this::showTravel
        );
    }

    // Настройка списка путешествий
    private void setupFeed(View view) {

        RecyclerView recyclerView =
                view.findViewById(R.id.rvTravels);

        // Сетка в две колонки
        StaggeredGridLayoutManager layoutManager =
                new StaggeredGridLayoutManager(
                        2,
                        StaggeredGridLayoutManager.VERTICAL
                );

        recyclerView.setLayoutManager(layoutManager);

        // Тестовые путешествия
        List<FeedAdapter.TravelItem> travels = new ArrayList<>();

        travels.add(new FeedAdapter.TravelItem(
                "Беловежская пуща",
                "Беловежская пуща",
                "Беловежская пуща — один из крупнейших и старейших лесных массивов Европы. Здесь можно увидеть уникальную природу и познакомиться с местной фауной.",
                255
        ));

        travels.add(new FeedAdapter.TravelItem(
                "Несвиж",
                "Удивительный Несвиж",
                "Несвиж — город с богатой историей и архитектурным наследием. Главной достопримечательностью является знаменитый Несвижский замок.",
                335
        ));

        travels.add(new FeedAdapter.TravelItem(
                "Брест",
                "Как не заскучать в Бресте",
                "Брест — один из крупнейших городов республики Беларусь. За 1000-ю историю он входил в состав нескольких государств, культура которых сформировала уникальную городскую атмосферу. Город — навсегда останется в мировой истории местом воинской славы и стойкости.",
                235
        ));

        travels.add(new FeedAdapter.TravelItem(
                "Витебск",
                "Идеальный тур по Витебску",
                "Витебск — один из старейших городов Беларуси. Здесь сочетаются историческая архитектура, культурные достопримечательности и живописные виды.",
                235
        ));

        travels.add(new FeedAdapter.TravelItem(
                "Минск",
                "Прогулка по столице",
                "Минск — столица Беларуси, в которой исторические улицы соседствуют с современной архитектурой. Здесь найдётся множество интересных мест для прогулок.",
                250
        ));

        travels.add(new FeedAdapter.TravelItem(
                "Гродно",
                "Выходные в Гродно",
                "Гродно известен своей старинной архитектурой, уютными улицами и красивыми видами на Неман.",
                280
        ));

        // Создаём адаптер
        FeedAdapter adapter = new FeedAdapter(
                travels,
                travel -> viewModel.selectTravel(travel)
        );

        recyclerView.setAdapter(adapter);
    }

    // Переключение между лентой и подробностями
    private void showTravel(FeedAdapter.TravelItem travel) {

        if (travel == null) {

            feedListScreen.setVisibility(View.VISIBLE);
            travelDetailScreen.setVisibility(View.GONE);

        } else {

            feedListScreen.setVisibility(View.GONE);
            travelDetailScreen.setVisibility(View.VISIBLE);

            // Заполняем экран данными выбранной карточки
            tvDetailCity.setText(travel.getCity());
            tvDetailTitle.setText(travel.getTitle());
            tvDetailDescription.setText(travel.getDescription());
        }
    }
}
