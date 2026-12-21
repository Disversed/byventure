package com.byventure.app.ui.trip.details;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.byventure.app.R;
import com.byventure.app.databinding.ItemTripEventBinding;
import com.byventure.app.ui.trip.details.TripDetailModels.EventItem;
import com.byventure.app.ui.trip.details.TripDetailModels.EventRow;
import com.byventure.app.ui.trip.new_trip.common.DateHeaderHolder;
import com.byventure.app.ui.trip.new_trip.common.TripFormats;

/** Read-only адаптер вкладки «События»: без кнопки добавления и без редактирования. */
public class TripDetailEventsAdapter extends ListAdapter<EventRow, RecyclerView.ViewHolder> {

    public TripDetailEventsAdapter() {
        super(new DiffUtil.ItemCallback<EventRow>() {
            @Override
            public boolean areItemsTheSame(@NonNull EventRow a, @NonNull EventRow b) {
                return a.getKey().equals(b.getKey());
            }

            @Override
            public boolean areContentsTheSame(@NonNull EventRow a, @NonNull EventRow b) {
                if (a instanceof EventRow.Item && b instanceof EventRow.Item) {
                    return ((EventRow.Item) a).event.equals(((EventRow.Item) b).event);
                }
                return true;
            }
        });
    }

    @Override
    public int getItemViewType(int position) {
        return getItem(position).getType();
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == EventRow.TYPE_HEADER) {
            return DateHeaderHolder.create(parent);
        }
        return new EventHolder(ItemTripEventBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        EventRow row = getItem(position);
        if (holder instanceof DateHeaderHolder) {
            ((DateHeaderHolder) holder).bind(((EventRow.DateHeader) row).date);
        } else {
            ((EventHolder) holder).bind(((EventRow.Item) row).event);
        }
    }

    static class EventHolder extends RecyclerView.ViewHolder {
        private final ItemTripEventBinding b;

        EventHolder(ItemTripEventBinding b) {
            super(b.getRoot());
            this.b = b;
        }

        void bind(EventItem event) {
            b.tvTitle.setText(TripDetailFormat.textOr(
                    event.title, itemView.getContext().getString(R.string.trip_detail_untitled)));

            if (event.time != null) {
                b.tvTime.setText(event.time.format(TripFormats.TIME));
                b.tvTime.setVisibility(View.VISIBLE);
            } else {
                b.tvTime.setVisibility(View.GONE);
            }

            if (TripDetailFormat.hasText(event.address)) {
                b.tvAddress.setText(event.address);
                b.tvAddress.setVisibility(View.VISIBLE);
            } else {
                b.tvAddress.setVisibility(View.GONE);
            }

            b.getRoot().setOnClickListener(null);
            b.getRoot().setClickable(false);
            b.getRoot().setFocusable(false);
            b.getRoot().setForeground(null);
        }
    }
}
