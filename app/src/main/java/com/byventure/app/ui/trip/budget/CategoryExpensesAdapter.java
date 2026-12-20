package com.byventure.app.ui.trip.budget;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.byventure.app.R;
import com.byventure.app.data.remote.dto.response.ExpenseResponse;
import com.byventure.app.databinding.ItemExpenseBinding;
import com.byventure.app.ui.trip.new_trip.common.TripFormats;

import java.util.Objects;

/** Список трат выбранной категории: название, дата, сумма и удаление. */
public class CategoryExpensesAdapter
        extends ListAdapter<ExpenseResponse, CategoryExpensesAdapter.Holder> {

    public interface Listener {
        void onDeleteClick(ExpenseResponse expense);
    }

    private final Listener listener;

    public CategoryExpensesAdapter(Listener listener) {
        super(new DiffUtil.ItemCallback<ExpenseResponse>() {
            @Override
            public boolean areItemsTheSame(@NonNull ExpenseResponse a, @NonNull ExpenseResponse b) {
                return Objects.equals(a.getId(), b.getId());
            }

            @Override
            public boolean areContentsTheSame(@NonNull ExpenseResponse a, @NonNull ExpenseResponse b) {
                return Objects.equals(a.getTitle(), b.getTitle())
                        && Objects.equals(a.getExpenseDate(), b.getExpenseDate())
                        && (a.getAmount() == null ? b.getAmount() == null
                        : b.getAmount() != null && a.getAmount().compareTo(b.getAmount()) == 0);
            }
        });
        this.listener = listener;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemExpenseBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        holder.bind(getItem(position));
    }

    class Holder extends RecyclerView.ViewHolder {
        private final ItemExpenseBinding b;

        Holder(ItemExpenseBinding b) {
            super(b.getRoot());
            this.b = b;
        }

        void bind(ExpenseResponse expense) {
            b.tvExpenseTitle.setText(expense.getTitle());
            b.tvExpenseDate.setText(expense.getExpenseDate() == null
                    ? ""
                    : expense.getExpenseDate().format(TripFormats.DATE));
            b.tvExpenseAmount.setText(b.getRoot().getContext().getString(
                    R.string.bel_rub, TripFormats.money(expense.getAmount())));
            b.btnDeleteExpense.setOnClickListener(v -> listener.onDeleteClick(expense));
        }
    }
}
