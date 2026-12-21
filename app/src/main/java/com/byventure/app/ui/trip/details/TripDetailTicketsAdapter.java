package com.byventure.app.ui.trip.details;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.byventure.app.R;
import com.byventure.app.databinding.ItemTripDetailTicketBinding;
import com.byventure.app.ui.trip.budget.BudgetVisuals;
import com.byventure.app.ui.trip.details.TripDetailModels.TicketItem;
import com.byventure.app.ui.trip.details.TripDetailModels.TicketRow;
import com.byventure.app.ui.trip.new_trip.common.DateHeaderHolder;
import com.byventure.app.ui.trip.new_trip.common.TripFormats;

/** Read-only адаптер вкладки «Билеты»: карточки билетов и броней по датам. */
public class TripDetailTicketsAdapter extends ListAdapter<TicketRow, RecyclerView.ViewHolder> {

    public TripDetailTicketsAdapter() {
        super(new DiffUtil.ItemCallback<TicketRow>() {
            @Override
            public boolean areItemsTheSame(@NonNull TicketRow a, @NonNull TicketRow b) {
                return a.getKey().equals(b.getKey());
            }

            @Override
            public boolean areContentsTheSame(@NonNull TicketRow a, @NonNull TicketRow b) {
                if (a instanceof TicketRow.Item && b instanceof TicketRow.Item) {
                    return ((TicketRow.Item) a).ticket.equals(((TicketRow.Item) b).ticket);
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
        if (viewType == TicketRow.TYPE_HEADER) {
            return DateHeaderHolder.create(parent);
        }
        return new TicketHolder(ItemTripDetailTicketBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        TicketRow row = getItem(position);
        if (holder instanceof DateHeaderHolder) {
            ((DateHeaderHolder) holder).bind(((TicketRow.DateHeader) row).date);
        } else {
            ((TicketHolder) holder).bind(((TicketRow.Item) row).ticket);
        }
    }

    static class TicketHolder extends RecyclerView.ViewHolder {
        private final ItemTripDetailTicketBinding b;

        TicketHolder(ItemTripDetailTicketBinding b) {
            super(b.getRoot());
            this.b = b;
        }

        void bind(TicketItem ticket) {
            b.tvTitle.setText(TripDetailFormat.textOr(
                    ticket.title, itemView.getContext().getString(R.string.trip_detail_untitled)));

            if (ticket.isTransport()) {
                b.ivCategory.setImageResource(R.drawable.ic_category_transport);
            } else {
                b.ivCategory.setImageResource(BudgetVisuals.iconRes(ticket.categoryCode, null));
            }

            if (TripDetailFormat.hasText(ticket.type)) {
                b.tvType.setText(typeLabel(ticket.type));
                b.tvType.setVisibility(View.VISIBLE);
            } else {
                b.tvType.setVisibility(View.GONE);
            }

            boolean hasFromAddress = TripDetailFormat.hasText(ticket.fromAddress);
            if (hasFromAddress) {
                b.tvFromAddress.setText(ticket.fromAddress);
                b.tvFromAddress.setVisibility(View.VISIBLE);
                b.dotFrom.setVisibility(View.VISIBLE);
            } else {
                b.tvFromAddress.setVisibility(View.GONE);
                b.dotFrom.setVisibility(View.INVISIBLE);
            }
            if (ticket.fromTime != null) {
                b.tvFromTime.setText(ticket.fromTime.format(TripFormats.TIME));
                b.tvFromTime.setVisibility(View.VISIBLE);
            } else {
                b.tvFromTime.setVisibility(View.GONE);
            }

            boolean showTo = ticket.isTransport()
                    && (TripDetailFormat.hasText(ticket.toAddress) || ticket.toTime != null);
            if (showTo) {
                b.groupTo.setVisibility(View.VISIBLE);
                if (TripDetailFormat.hasText(ticket.toAddress)) {
                    b.tvToAddress.setText(ticket.toAddress);
                    b.tvToAddress.setVisibility(View.VISIBLE);
                } else {
                    b.tvToAddress.setVisibility(View.GONE);
                }
                if (ticket.toTime != null) {
                    b.tvToTime.setText(ticket.toTime.format(TripFormats.TIME));
                    b.tvToTime.setVisibility(View.VISIBLE);
                } else {
                    b.tvToTime.setVisibility(View.GONE);
                }
            } else {
                b.groupTo.setVisibility(View.GONE);
            }

            b.getRoot().setOnClickListener(null);
            b.getRoot().setClickable(false);
            b.getRoot().setFocusable(false);
            b.getRoot().setForeground(null);
        }

        private String typeLabel(String type) {
            if ("TRANSPORT_TICKET".equalsIgnoreCase(type)) {
                return itemView.getContext().getString(R.string.trip_detail_type_transport);
            }
            if ("BOOKING".equalsIgnoreCase(type)) {
                return itemView.getContext().getString(R.string.trip_detail_type_booking);
            }
            return type;
        }
    }
}
