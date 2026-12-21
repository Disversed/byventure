package com.byventure.app.ui.trip.budget;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.byventure.app.data.remote.dto.response.BudgetCategoryBreakdownResponse;
import com.byventure.app.data.remote.dto.response.BudgetResponse;
import com.byventure.app.data.remote.dto.response.ExpenseResponse;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Состояние вкладки "Бюджет": режимы "Весь" / "Сегодня" и разбивка по категориям.
 *
 * Данные не запрашивает сам - их передаёт TripViewModel (общий для всего текущего
 * путешествия), а этот класс только раскладывает их по выбранному режиму.
 *
 * Режим "Сегодня": план и остаток - по всей поездке, потрачено и разбивка -
 * только по тратам с датой "сегодня" (отдельного дневного лимита на сервере нет).
 */
public class TripBudgetViewModel extends ViewModel {

    public enum BudgetMode { ALL, TODAY }

    private static final BigDecimal ZERO = new BigDecimal("0");

    private final MutableLiveData<BudgetMode> currentMode = new MutableLiveData<>(BudgetMode.ALL);
    private final MutableLiveData<BudgetSummaryModel> budgetSummary = new MutableLiveData<>();
    private final MutableLiveData<List<CategoryExpenseModel>> categoriesList =
            new MutableLiveData<>(Collections.<CategoryExpenseModel>emptyList());

    private BudgetResponse budget;
    private List<ExpenseResponse> expenses = Collections.emptyList();

    public LiveData<BudgetMode> getCurrentMode() {
        return currentMode;
    }

    public LiveData<BudgetSummaryModel> getBudgetSummary() {
        return budgetSummary;
    }

    public LiveData<List<CategoryExpenseModel>> getCategoriesList() {
        return categoriesList;
    }

    /** Свежий бюджет с сервера (может быть null, если бюджет ещё не задан). */
    public void setBudget(BudgetResponse budget) {
        this.budget = budget;
        recompute();
    }

    /** Свежий список трат поездки. */
    public void setExpenses(List<ExpenseResponse> expenses) {
        this.expenses = expenses == null ? Collections.<ExpenseResponse>emptyList() : expenses;
        recompute();
    }

    public void setMode(BudgetMode mode) {
        currentMode.setValue(mode);
        recompute();
    }

    private void recompute() {
        BudgetResponse b = budget;
        if (b == null) {
            budgetSummary.setValue(null);
            categoriesList.setValue(Collections.<CategoryExpenseModel>emptyList());
            return;
        }

        BigDecimal planned = nonNull(b.getTotalAmount());
        BigDecimal spentAll = nonNull(b.getSpentAmount());
        BigDecimal remainingAll = b.getRemainingAmount() != null
                ? b.getRemainingAmount()
                : planned.subtract(spentAll);

        BudgetMode mode = currentMode.getValue() == null ? BudgetMode.ALL : currentMode.getValue();

        if (mode == BudgetMode.ALL) {
            budgetSummary.setValue(new BudgetSummaryModel(planned, spentAll, remainingAll));
            categoriesList.setValue(buildAllCategories(b));
            return;
        }

        LocalDate today = LocalDate.now();
        Map<Integer, BigDecimal> spentTodayByCategory = new HashMap<>();
        BigDecimal spentToday = ZERO;
        for (ExpenseResponse expense : expenses) {
            if (expense.getAmount() == null || !today.equals(expense.getExpenseDate())) continue;
            if (expense.getCategoryId() != null) {
                spentTodayByCategory.merge(expense.getCategoryId(), expense.getAmount(), BigDecimal::add);
            }
            spentToday = spentToday.add(expense.getAmount());
        }

        budgetSummary.setValue(new BudgetSummaryModel(planned, spentToday, remainingAll));
        categoriesList.setValue(buildTodayCategories(b, spentTodayByCategory));
    }

    private List<CategoryExpenseModel> buildAllCategories(BudgetResponse budget) {
        List<CategoryExpenseModel> result = new ArrayList<>();
        if (budget.getCategories() != null) {
            for (BudgetCategoryBreakdownResponse item : budget.getCategories()) {
                result.add(new CategoryExpenseModel(
                        item.getId(),
                        BudgetCategory.fromCode(item.getCode()),
                        item.getName(),
                        nonNull(item.getSpentAmount())
                ));
            }
        }
        return result;
    }

    private List<CategoryExpenseModel> buildTodayCategories(BudgetResponse budget,
                                                            Map<Integer, BigDecimal> spentTodayByCategory) {
        List<CategoryExpenseModel> result = new ArrayList<>();
        if (budget.getCategories() == null) return result;
        for (BudgetCategoryBreakdownResponse item : budget.getCategories()) {
            BigDecimal spent = item.getId() == null
                    ? null
                    : spentTodayByCategory.get(item.getId());
            if (spent == null || spent.signum() == 0) continue;
            result.add(new CategoryExpenseModel(
                    item.getId(),
                    BudgetCategory.fromCode(item.getCode()),
                    item.getName(),
                    spent
            ));
        }
        return result;
    }

    private static BigDecimal nonNull(BigDecimal value) {
        return value == null ? ZERO : value;
    }

    public static class BudgetSummaryModel {
        public final BigDecimal planned;
        public final BigDecimal spent;
        public final BigDecimal remaining;

        public BudgetSummaryModel(BigDecimal planned, BigDecimal spent, BigDecimal remaining) {
            this.planned = planned;
            this.spent = spent;
            this.remaining = remaining;
        }
    }

    public static class CategoryExpenseModel {
        /** ID категории на сервере - по нему открываются траты категории. */
        public final Integer categoryId;
        /** Может быть null, если сервер вернул неизвестный код категории. */
        public final BudgetCategory category;
        public final String name;
        public final BigDecimal spent;

        public CategoryExpenseModel(Integer categoryId,
                                    BudgetCategory category,
                                    String name,
                                    BigDecimal spent) {
            this.categoryId = categoryId;
            this.category = category;
            this.name = name;
            this.spent = spent;
        }
    }
}
