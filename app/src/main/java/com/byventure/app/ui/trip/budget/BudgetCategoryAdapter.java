package com.byventure.app.ui.trip.budget;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.ListAdapter;
import androidx.recyclerview.widget.RecyclerView;

import com.byventure.app.databinding.ItemBudgetCategoryBinding;
import com.byventure.app.ui.trip.details.TripDetailFormat;

import java.util.Locale;

/** Read-only список категорий бюджета с иконками и реальными суммами. */
public class BudgetCategoryAdapter extends ListAdapter<BudgetCategoryItem, BudgetCategoryAdapter.Holder> {

    public BudgetCategoryAdapter() {
        super(new DiffUtil.ItemCallback<BudgetCategoryItem>() {
            @Override
            public boolean areItemsTheSame(@NonNull BudgetCategoryItem a,
                                           @NonNull BudgetCategoryItem b) {
                return key(a).equals(key(b));
            }

            @Override
            public boolean areContentsTheSame(@NonNull BudgetCategoryItem a,
                                              @NonNull BudgetCategoryItem b) {
                return a.equals(b);
            }

            private String key(BudgetCategoryItem item) {
                if (item.code != null && !item.code.trim().isEmpty()) {
                    return "code:" + item.code.trim().toUpperCase(Locale.ROOT);
                }
                if (item.name != null && !item.name.trim().isEmpty()) {
                    return "name:" + item.name.trim();
                }
                return "amount:" + item.spent.toPlainString();
            }
        });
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

    static class Holder extends RecyclerView.ViewHolder {
        private final ItemBudgetCategoryBinding binding;

        Holder(ItemBudgetCategoryBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(BudgetCategoryItem item) {
            binding.ivCategoryIcon.setImageResource(
                    BudgetVisuals.iconRes(item.code, item.iconKey));
            binding.tvCategoryName.setText(BudgetVisuals.categoryName(
                    itemView.getContext(), item.name, item.code));
            binding.tvCategorySum.setText(
                    TripDetailFormat.formatAmount(item.spent, item.currency));
        }
    }
}
