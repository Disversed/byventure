package com.byventure.app.ui.trip.budget;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.byventure.app.R;
import com.byventure.app.databinding.ItemBudgetCategoryBinding;
import com.byventure.app.ui.trip.new_trip.common.TripFormats;

import java.util.Objects;

/**
 * Строки разбивки бюджета по категориям на вкладке "Бюджет".
 * Нажатие на строку открывает экран трат этой категории.
 */
public class BudgetCategoryAdapter
        extends ListAdapter<TripBudgetViewModel.CategoryExpenseModel, BudgetCategoryAdapter.Holder> {

    public interface Listener {
        void onCategoryClick(TripBudgetViewModel.CategoryExpenseModel item);
    }

    private final Listener listener;

    public BudgetCategoryAdapter(Listener listener) {
        super(new DiffUtil.ItemCallback<TripBudgetViewModel.CategoryExpenseModel>() {
            @Override
            public boolean areItemsTheSame(@NonNull TripBudgetViewModel.CategoryExpenseModel a,
                                           @NonNull TripBudgetViewModel.CategoryExpenseModel b) {
                return Objects.equals(a.categoryId, b.categoryId)
                        && a.category == b.category
                        && Objects.equals(a.name, b.name);
            }

            @Override
            public boolean areContentsTheSame(@NonNull TripBudgetViewModel.CategoryExpenseModel a,
                                              @NonNull TripBudgetViewModel.CategoryExpenseModel b) {
                return a.spent.compareTo(b.spent) == 0;
            }
        });
        this.listener = listener;
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemBudgetCategoryBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        holder.bind(getItem(position));
    }

    class Holder extends RecyclerView.ViewHolder {
        private final ItemBudgetCategoryBinding b;

        Holder(ItemBudgetCategoryBinding b) {
            super(b.getRoot());
            this.b = b;
        }

        void bind(TripBudgetViewModel.CategoryExpenseModel item) {
            if (item.category != null) {
                b.ivCategoryIcon.setImageResource(item.category.coloredIconRes());
                b.tvCategoryName.setText(item.category.labelRes);
            } else {
                // Неизвестный код категории с сервера: показываем хотя бы название и сумму.
                b.tvCategoryName.setText(item.name == null ? "" : item.name);
            }
            b.tvCategorySum.setText(b.getRoot().getContext().getString(
                    R.string.bel_rub, TripFormats.money(item.spent)));
            b.getRoot().setOnClickListener(v -> listener.onCategoryClick(item));
        }
    }
}
