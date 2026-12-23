package com.byventure.app.ui.feed;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.byventure.app.R;
import com.byventure.app.ui.common.RemoteImageLoader;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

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
        this.travels.addAll(travels);
        this.listener = listener;
        this.favouriteListener = favouriteListener;
    }

    public void setItems(List<TravelItem> items) {
        travels.clear();
        travels.addAll(items);
        notifyDataSetChanged();
    }

    public void setFavouriteIds(Set<Long> ids) {
        favouriteIds = new HashSet<>(ids);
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

        holder.title.setText(travel.getTitle());

        ViewGroup.LayoutParams params =
                holder.image.getLayoutParams();

        params.height = (int) (
                travel.getImageHeight()
                        * holder.itemView.getResources()
                        .getDisplayMetrics().density
        );

        holder.image.setLayoutParams(params);
        RemoteImageLoader.bind(holder.image, travel.getCoverPhotoUrl());

        boolean favourite = favouriteIds.contains(travel.getPublicationId());
        holder.bookmark.setImageResource(
                favourite
                        ? R.drawable.ic_bookmark_feed
                        : R.drawable.ic_bookmark_outline_feed
        );

        holder.itemView.setOnClickListener(v -> listener.onTravelClick(travel));
        holder.bookmark.setOnClickListener(v -> favouriteListener.onFavouriteClick(travel));
    }

    @Override
    public int getItemCount() {
        return travels.size();
    }

    static class TravelViewHolder extends RecyclerView.ViewHolder {

        ImageView image;
        TextView title;
        ImageButton bookmark;

        public TravelViewHolder(@NonNull View itemView) {
            super(itemView);

            image = itemView.findViewById(R.id.travelImage);
            title = itemView.findViewById(R.id.tvTravelTitle);
            bookmark = itemView.findViewById(R.id.btnBookmark);
        }
    }

    public static class TravelItem {

        private final long publicationId;
        private final long travelId;
        private final String title;
        private final String description;
        private final int imageHeight;
        private final String coverPhotoUrl;

        public TravelItem(
                long publicationId,
                long travelId,
                String title,
                String description,
                int imageHeight,
                String coverPhotoUrl
        ) {
            this.publicationId = publicationId;
            this.travelId = travelId;
            this.title = title;
            this.description = description;
            this.imageHeight = imageHeight;
            this.coverPhotoUrl = coverPhotoUrl;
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

        public String getCoverPhotoUrl() {
            return coverPhotoUrl;
        }
    }
}
