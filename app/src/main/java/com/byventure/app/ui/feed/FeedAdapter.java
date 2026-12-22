package com.byventure.app.ui.feed;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.RecyclerView;

import com.byventure.app.R;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Адаптер карточек публикаций в двухколоночной сетке ленты и избранного.
 * Отображает заголовок, высоту обложки и состояние закладки.
 */
public class FeedAdapter extends RecyclerView.Adapter<FeedAdapter.TravelViewHolder> {

    private final List<TravelItem> travels = new ArrayList<>();
    private final OnTravelClickListener listener;
    private final OnFavouriteClickListener favouriteListener;
    private Set<Long> favouriteIds = Collections.emptySet();

    public interface OnTravelClickListener {
        void onTravelClick(TravelItem travel);
    }

    public interface OnFavouriteClickListener {
        void onFavouriteClick(TravelItem travel);
    }

    public FeedAdapter(
            List<TravelItem> travels,
            OnTravelClickListener listener,
            OnFavouriteClickListener favouriteListener
    ) {
        if (travels != null) {
            this.travels.addAll(travels);
        }
        this.listener = listener;
        this.favouriteListener = favouriteListener;
    }

    /** Полностью заменяет список карточек и перерисовывает адаптер. */
    public void setItems(@Nullable List<TravelItem> items) {
        travels.clear();
        if (items != null) {
            travels.addAll(items);
        }
        notifyDataSetChanged();
    }

    /** Обновляет набор id избранных публикаций для отрисовки закладок. */
    public void setFavouriteIds(@Nullable Set<Long> ids) {
        favouriteIds = ids == null
                ? Collections.emptySet()
                : new HashSet<>(ids);
        notifyItemRangeChanged(0, travels.size());
    }

    @NonNull
    @Override
    public TravelViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent,
            int viewType
    ) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_feed_travel, parent, false);

        return new TravelViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull TravelViewHolder holder,
            int position
    ) {
        TravelItem travel = travels.get(position);

        String title = travel.getTitle();
        if (title == null || title.trim().isEmpty()) {
            title = holder.itemView.getContext()
                    .getString(R.string.profile_untitled);
        }
        holder.title.setText(title);

        // Задаём индивидуальную высоту заглушки
        ViewGroup.LayoutParams params =
                holder.image.getLayoutParams();

        params.height = (int) (
                travel.getImageHeight()
                        * holder.itemView.getResources()
                        .getDisplayMetrics().density
        );

        holder.image.setLayoutParams(params);

        boolean favourite = favouriteIds.contains(travel.getPublicationId());
        holder.bookmark.setImageResource(
                favourite
                        ? R.drawable.ic_bookmark_feed
                        : R.drawable.ic_bookmark_outline_feed
        );
        holder.bookmark.setContentDescription(
                holder.itemView.getContext().getString(
                        favourite
                                ? R.string.feed_favourite_remove
                                : R.string.feed_favourite_add
                )
        );

        // Открытие выбранного путешествия
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onTravelClick(travel);
            }
        });

        // Добавление/удаление из избранного
        holder.bookmark.setOnClickListener(v -> {
            if (favouriteListener != null) {
                favouriteListener.onFavouriteClick(travel);
            }
        });
    }

    @Override
    public int getItemCount() {
        return travels.size();
    }

    static class TravelViewHolder extends RecyclerView.ViewHolder {

        View image;
        TextView title;
        ImageButton bookmark;

        public TravelViewHolder(@NonNull View itemView) {
            super(itemView);

            image = itemView.findViewById(R.id.travelImage);
            title = itemView.findViewById(R.id.tvTravelTitle);
            bookmark = itemView.findViewById(R.id.btnBookmark);
        }
    }

    /** Модель одной карточки публикации: id, заголовок, описание и высота обложки. */
    public static class TravelItem {

        private final long publicationId;
        private final long travelId;
        private final String title;
        private final String description;
        private final int imageHeight;

        public TravelItem(
                long publicationId,
                long travelId,
                String title,
                String description,
                int imageHeight
        ) {
            this.publicationId = publicationId;
            this.travelId = travelId;
            this.title = title;
            this.description = description;
            this.imageHeight = imageHeight;
        }

        public long getPublicationId() {
            return publicationId;
        }

        public long getTravelId() {
            return travelId;
        }

        public String getTitle() {
            return title;
        }

        public String getDescription() {
            return description;
        }

        public int getImageHeight() {
            return imageHeight;
        }
    }
}
