package com.byventure.app.ui.main;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.byventure.app.databinding.ItemTicketBinding;
import com.byventure.app.ui.trip.budget.BudgetCategory;
import com.byventure.app.ui.trip.model.TripEntry;
import com.byventure.app.ui.trip.new_trip.common.TripFormats;

/** Список билетов и броней на главном экране текущего путешествия. */
public class MainTicketsAdapter extends ListAdapter<TripEntry, MainTicketsAdapter.Holder> {

    public interface Listener {
        void onTicketClick(TripEntry entry);
    }

    private final Listener listener;

    public MainTicketsAdapter(Listener listener) {
        super(new DiffUtil.ItemCallback<TripEntry>() {
            @Override
            public boolean areItemsTheSame(@NonNull TripEntry a, @NonNull TripEntry b) {
                return a.getId().equals(b.getId());
            }

            @Override
            public boolean areContentsTheSame(@NonNull TripEntry a, @NonNull TripEntry b) {
                return a.equals(b);
            }
        });
        this.listener = listener;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemTicketBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        holder.bind(getItem(position));
    }

    class Holder extends RecyclerView.ViewHolder {
        private final ItemTicketBinding b;

        Holder(ItemTicketBinding b) {
            super(b.getRoot());
            this.b = b;
        }

        void bind(TripEntry entry) {
            b.tvTicketTitle.setText(entry.getTitle());
            BudgetCategory category = entry.getCategory();
            b.vTicketIcon.setBackgroundResource(category.coloredIconRes());
            b.tvTicketAddress.setText(entry.getFromAddress());
            b.tvTicketTime.setText(entry.getFromTime().format(TripFormats.TIME));
            b.getRoot().setOnClickListener(v -> listener.onTicketClick(entry));
        }
    }
}
