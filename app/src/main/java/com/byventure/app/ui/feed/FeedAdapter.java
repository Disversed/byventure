
package com.byventure.app.ui.feed;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.byventure.app.R;

import java.util.List;

public class FeedAdapter extends RecyclerView.Adapter<FeedAdapter.TravelViewHolder> {

    private final List<TravelItem> travels;
    private final OnTravelClickListener listener;

    public interface OnTravelClickListener {
        void onTravelClick(TravelItem travel);
    }

    public FeedAdapter(
            List<TravelItem> travels,
            OnTravelClickListener listener
    ) {
        this.travels = travels;
        this.listener = listener;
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

        // Задаём индивидуальную высоту заглушки
        ViewGroup.LayoutParams params =
                holder.image.getLayoutParams();

        params.height = (int) (
                travel.getImageHeight()
                        * holder.itemView.getResources()
                        .getDisplayMetrics().density
        );

        holder.image.setLayoutParams(params);

        // Открытие выбранного путешествия
        holder.itemView.setOnClickListener(v ->
                listener.onTravelClick(travel)
        );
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

    // Модель одного путешествия
    public static class TravelItem {

        private final String city;
        private final String title;
        private final String description;
        private final int imageHeight;

        public TravelItem(
                String city,
                String title,
                String description,
                int imageHeight
        ) {
            this.city = city;
            this.title = title;
            this.description = description;
            this.imageHeight = imageHeight;
        }

        public String getCity() {
            return city;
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
