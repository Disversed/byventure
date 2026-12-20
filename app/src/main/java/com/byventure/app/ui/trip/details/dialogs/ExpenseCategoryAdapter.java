package com.byventure.app.ui.trip.details.dialogs;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.byventure.app.databinding.ItemCategorySelectionBinding;
import com.byventure.app.ui.trip.budget.BudgetCategory;

import java.util.ArrayList;
import java.util.List;

/**
 * Горизонтальный выбор категории траты в попапе "Добавить чек".
 * Показывает только категории, выбранные в бюджете поездки.
 */
public class ExpenseCategoryAdapter
        extends RecyclerView.Adapter<ExpenseCategoryAdapter.Holder> {

    public interface Listener {
        void onCategorySelected(BudgetCategory category);
    }

    private final List<BudgetCategory> categories = new ArrayList<>();
    private final Listener listener;
    private int selectedIndex = RecyclerView.NO_POSITION;

    public ExpenseCategoryAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submit(List<BudgetCategory> newCategories) {
        categories.clear();
        if (newCategories != null) categories.addAll(newCategories);
        if (selectedIndex >= categories.size()) selectedIndex = RecyclerView.NO_POSITION;
        notifyDataSetChanged();
    }

    public void clearSelection() {
        selectedIndex = RecyclerView.NO_POSITION;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new Holder(ItemCategorySelectionBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull Holder holder, int position) {
        holder.bind(categories.get(position), position == selectedIndex);
    }

    @Override
    public int getItemCount() {
        return categories.size();
    }

    class Holder extends RecyclerView.ViewHolder {
        private final ItemCategorySelectionBinding b;

        Holder(ItemCategorySelectionBinding b) {
            super(b.getRoot());
            this.b = b;
        }

        void bind(BudgetCategory category, boolean selected) {
            b.ivCategoryIcon.setImageResource(category.coloredIconRes());
            b.tvCategoryTitle.setText(category.labelRes);
            // выбор категории подсвечиваем прозрачностью и жирностью подписи
            b.ivCategoryIcon.setAlpha(selected ? 1f : 0.45f);
            b.tvCategoryTitle.setAlpha(selected ? 1f : 0.6f);
            b.getRoot().setSelected(selected);

            b.getRoot().setOnClickListener(v -> {
                int position = getBindingAdapterPosition();
                if (position == RecyclerView.NO_POSITION) return;
                selectedIndex = position;
                notifyDataSetChanged();
                listener.onCategorySelected(category);
            });
        }
    }
}
