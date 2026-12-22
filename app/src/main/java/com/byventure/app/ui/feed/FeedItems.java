package com.byventure.app.ui.feed;

import android.content.Context;

import androidx.annotation.Nullable;

import com.byventure.app.R;
import com.byventure.app.data.remote.ApiError;
import com.byventure.app.data.remote.dto.response.PublicationResponse;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Преобразование серверных публикаций в карточки ленты.
 *
 * Описания демонстрационных поездок намеренно хранятся не в MySQL, а рядом
 * с приложением и сопоставляются с опубликованными поездками по названию.
 * Высоты обложек сохранены от прежнего дизайна карточек ленты.
 */
public final class FeedItems {

    private static final Map<String, String> DESCRIPTIONS = new HashMap<>();
    private static final Map<String, Integer> IMAGE_HEIGHTS = new HashMap<>();

    static {
        DESCRIPTIONS.put(
                "Беловежская пуща",
                "Беловежская пуща — один из крупнейших и старейших лесных массивов Европы. Здесь можно увидеть уникальную природу и познакомиться с местной фауной."
        );
        DESCRIPTIONS.put(
                "Удивительный Несвиж",
                "Несвиж — город с богатой историей и архитектурным наследием. Главной достопримечательностью является знаменитый Несвижский замок."
        );
        DESCRIPTIONS.put(
                "Как не заскучать в Бресте",
                "Брест — один из крупнейших городов республики Беларусь. За 1000-ю историю он входил в состав нескольких государств, культура которых сформировала уникальную городскую атмосферу. Город — навсегда останется в мировой истории местом воинской славы и стойкости."
        );
        DESCRIPTIONS.put(
                "Идеальный тур по Витебску",
                "Витебск — один из старейших городов Беларуси. Здесь сочетаются историческая архитектура, культурные достопримечательности и живописные виды."
        );
        DESCRIPTIONS.put(
                "Прогулка по столице",
                "Минск — столица Беларуси, в которой исторические улицы соседствуют с современной архитектурой. Здесь найдётся множество интересных мест для прогулок."
        );
        DESCRIPTIONS.put(
                "Выходные в Гродно",
                "Гродно известен своей старинной архитектурой, уютными улицами и красивыми видами на Неман."
        );

        IMAGE_HEIGHTS.put("Беловежская пуща", 255);
        IMAGE_HEIGHTS.put("Удивительный Несвиж", 335);
        IMAGE_HEIGHTS.put("Как не заскучать в Бресте", 235);
        IMAGE_HEIGHTS.put("Идеальный тур по Витебску", 235);
        IMAGE_HEIGHTS.put("Прогулка по столице", 250);
        IMAGE_HEIGHTS.put("Выходные в Гродно", 280);
    }

    private FeedItems() {
    }

    /** Преобразует весь список ответов сервера в карточки ленты. */
    public static List<FeedAdapter.TravelItem> fromPublications(
            @Nullable List<PublicationResponse> publications
    ) {
        List<FeedAdapter.TravelItem> result = new ArrayList<>();
        if (publications == null) {
            return result;
        }
        for (PublicationResponse publication : publications) {
            FeedAdapter.TravelItem item = fromPublication(publication);
            if (item != null) {
                result.add(item);
            }
        }
        return result;
    }

    /** Преобразует одну публикацию в карточку, подставляя описание и высоту по заголовку. */
    @Nullable
    public static FeedAdapter.TravelItem fromPublication(
            @Nullable PublicationResponse publication
    ) {
        if (publication == null
                || publication.getId() == null
                || publication.getTravelId() == null
                || publication.getTravelId() <= 0L) {
            return null;
        }

        String title = publication.getTitle() == null
                ? ""
                : publication.getTitle().trim();

        String description = publication.getDescription();
        if (description == null || description.trim().isEmpty()) {
            description = DESCRIPTIONS.get(title);
        }
        if (description == null) {
            description = "";
        }

        Integer height = IMAGE_HEIGHTS.get(title);
        int imageHeight = height == null ? 235 : height;

        return new FeedAdapter.TravelItem(
                publication.getId(),
                publication.getTravelId(),
                title,
                description,
                imageHeight
        );
    }

    /** Превращает ApiError в понятное пользователю сообщение или возвращает fallback. */
    public static String errorMessage(
            Context context,
            @Nullable ApiError error,
            String fallback
    ) {
        if (error == null) {
            return fallback;
        }
        if (error.isNetworkError()) {
            return context.getString(R.string.auth_error_network);
        }
        String message = error.getMessage();
        if (message != null && !message.trim().isEmpty()) {
            return message;
        }
        return fallback;
    }
}
