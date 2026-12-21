package com.byventure.app.ui.trip.details;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.byventure.app.R;
import com.byventure.app.databinding.ItemRoutePointBinding;
import com.byventure.app.ui.trip.details.TripDetailModels.RouteRow;
import com.byventure.app.ui.trip.new_trip.common.DateHeaderHolder;
import com.byventure.app.ui.trip.new_trip.common.TripFormats;

/** Адаптер вкладки «Маршрут»: таймлайн событий и билетов, сгруппированный по датам. */
public class TripRouteAdapter extends ListAdapter<RouteRow, RecyclerView.ViewHolder> {

    public TripRouteAdapter() {
        super(new DiffUtil.ItemCallback<RouteRow>() {
            @Override
            public boolean areItemsTheSame(@NonNull RouteRow a, @NonNull RouteRow b) {
                return a.getKey().equals(b.getKey());
            }

            @Override
            public boolean areContentsTheSame(@NonNull RouteRow a, @NonNull RouteRow b) {
                if (a instanceof RouteRow.Point && b instanceof RouteRow.Point) {
                    return a.equals(b);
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
        if (viewType == RouteRow.TYPE_HEADER) {
            return DateHeaderHolder.create(parent);
        }
        return new PointHolder(ItemRoutePointBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        RouteRow row = getItem(position);
        if (holder instanceof DateHeaderHolder) {
            ((DateHeaderHolder) holder).bind(((RouteRow.DateHeader) row).date);
        } else {
            ((PointHolder) holder).bind((RouteRow.Point) row);
        }
    }

    static class PointHolder extends RecyclerView.ViewHolder {
        private final ItemRoutePointBinding b;

        PointHolder(ItemRoutePointBinding b) {
            super(b.getRoot());
            this.b = b;
        }

        void bind(RouteRow.Point point) {
            b.tvTitle.setText(TripDetailFormat.textOr(
                    point.title, itemView.getContext().getString(R.string.trip_detail_untitled)));

            if (TripDetailFormat.hasText(point.subtitle)) {
                b.tvSubtitle.setText(point.subtitle);
                b.tvSubtitle.setVisibility(View.VISIBLE);
            } else {
                b.tvSubtitle.setVisibility(View.GONE);
            }

            if (point.time != null) {
                b.tvTime.setText(point.time.format(TripFormats.TIME));
                b.tvTime.setVisibility(View.VISIBLE);
            } else {
                b.tvTime.setVisibility(View.GONE);
            }

            int background = point.first && point.last ? R.drawable.bg_card
                    : point.first ? R.drawable.bg_card_top
                    : point.last ? R.drawable.bg_card_bottom
                    : R.drawable.bg_card_middle;
            b.getRoot().setBackgroundResource(background);
            b.lineTop.setVisibility(point.first ? View.GONE : View.VISIBLE);
            b.lineBottom.setVisibility(point.last ? View.GONE : View.VISIBLE);
        }
    }
}
