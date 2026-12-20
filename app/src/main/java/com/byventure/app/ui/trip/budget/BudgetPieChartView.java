package com.byventure.app.ui.trip.budget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.byventure.app.R;

import java.util.ArrayList;
import java.util.List;

/**
 * Кольцевая диаграмма расходов по категориям бюджета.
 *
 * Секторы строятся по потраченным суммам (CategoryExpenseModel.spent),
 * цвет сектора берётся из цвета категории (BudgetCategory.colorRes).
 * В центре - пустое круглое отверстие, между секторами - небольшие зазоры,
 * на секторах - примерный процент трат (скрывается, если сектор слишком мал).
 * Нулевые траты в диаграмму не попадают. Если трат нет - рисуется пустое кольцо.
 */
public class BudgetPieChartView extends View {

    /** Отношение внутреннего радиуса отверстия к внешнему. */
    private static final float INNER_RADIUS_RATIO = 0.36f;
    /** Ширина зазора между секторами в dp. */
    private static final float GAP_DP = 2.5f;
    /** Минимальный угол сектора, при котором показывается процент. */
    private static final float MIN_LABEL_SWEEP_DEG = 18f;
    /** Размер подписи с процентом в sp. */
    private static final float LABEL_TEXT_SP = 14f;

    private final Paint ringPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF oval = new RectF();
    private final List<Sector> sectors = new ArrayList<>();

    public BudgetPieChartView(Context context) {
        super(context);
        init();
    }

    public BudgetPieChartView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public BudgetPieChartView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        ringPaint.setStyle(Paint.Style.STROKE);
        ringPaint.setStrokeCap(Paint.Cap.BUTT);

        labelPaint.setStyle(Paint.Style.FILL);
        labelPaint.setColor(Color.WHITE);
        labelPaint.setTextAlign(Paint.Align.CENTER);
        labelPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.NORMAL));
        float density = getResources().getDisplayMetrics().scaledDensity;
        labelPaint.setTextSize(LABEL_TEXT_SP * density);
    }

    /**
     * Данные для диаграммы: список категорий с потраченными суммами.
     * Вызывается при смене режима "Весь / Сегодня" и после обновления бюджета.
     */
    public void setData(@Nullable List<TripBudgetViewModel.CategoryExpenseModel> categories) {
        sectors.clear();
        if (categories != null) {
            for (TripBudgetViewModel.CategoryExpenseModel item : categories) {
                if (item == null || item.spent == null || item.spent.signum() <= 0) continue;
                int color = item.category != null
                        ? ContextCompat.getColor(getContext(), item.category.colorRes)
                        : Color.parseColor("#9E9E9E");
                sectors.add(new Sector(item.spent.doubleValue(), color));
            }
        }
        invalidate();
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);

        float width = getWidth();
        float height = getHeight();
        float size = Math.min(width, height);
        if (size <= 0) return;

        float cx = width / 2f;
        float cy = height / 2f;
        float density = getResources().getDisplayMetrics().density;
        float outerRadius = size / 2f - density; // небольшой отступ под сглаживание
        float innerRadius = outerRadius * INNER_RADIUS_RATIO;
        float ringRadius = (outerRadius + innerRadius) / 2f;
        float strokeWidth = outerRadius - innerRadius;

        oval.set(cx - ringRadius, cy - ringRadius, cx + ringRadius, cy + ringRadius);

        if (sectors.isEmpty()) {
            // Трат пока нет - пустое нейтральное кольцо без подписей.
            ringPaint.setColor(ContextCompat.getColor(getContext(), R.color.disabled_component));
            ringPaint.setStrokeWidth(strokeWidth);
            canvas.drawArc(oval, 0f, 360f, false, ringPaint);
            return;
        }

        double total = 0;
        for (Sector sector : sectors) total += sector.amount;
        if (total <= 0) return;

        // Угловой размер зазора считаем по средней линии кольца, чтобы он выглядел
        // одинаковым по толщине и не зависел от размера View.
        float gapDeg = (float) Math.toDegrees(GAP_DP * density / ringRadius);
        float sectorsCount = sectors.size();
        ringPaint.setStrokeWidth(strokeWidth);

        float startAngle = -90f;
        for (Sector sector : sectors) {
            float rawSweep = (float) (sector.amount / total * 360.0);
            float gap = sectorsCount > 1 ? gapDeg : 0f;
            // Совсем маленький сектор (уже самого зазора) не должен исчезать.
            float visibleSweep = rawSweep > gap * 1.5f
                    ? Math.max(rawSweep - gap, 0.3f)
                    : rawSweep;

            ringPaint.setColor(sector.color);
            canvas.drawArc(
                    oval,
                    startAngle + (sectorsCount > 1 ? (rawSweep - visibleSweep) / 2f : 0f),
                    visibleSweep,
                    false,
                    ringPaint
            );
            sector.startAngle = startAngle;
            sector.sweepAngle = rawSweep;
            startAngle += rawSweep;
        }

        drawLabels(canvas, cx, cy, ringRadius, total, density);
    }

    private void drawLabels(Canvas canvas,
                            float cx,
                            float cy,
                            float labelRadius,
                            double total,
                            float density) {
        Paint.FontMetrics metrics = labelPaint.getFontMetrics();
        for (Sector sector : sectors) {
            // Слишком маленький сектор - процент не помещается и не показывается.
            if (sector.sweepAngle < MIN_LABEL_SWEEP_DEG) continue;

            int percent = (int) Math.round(sector.amount / total * 100.0);
            String label = percent + "%";

            // Дополнительно проверяем, что текст влезает в хорду сектора на средней линии.
            float textWidth = labelPaint.measureText(label);
            float chord = (float) (2.0 * labelRadius * Math.sin(Math.toRadians(sector.sweepAngle) / 2.0));
            if (textWidth > chord - 4f * density) continue;

            double midRadians = Math.toRadians(sector.startAngle + sector.sweepAngle / 2.0);
            float labelX = cx + (float) (labelRadius * Math.cos(midRadians));
            float labelY = cy + (float) (labelRadius * Math.sin(midRadians));
            float baseline = labelY - (metrics.ascent + metrics.descent) / 2f;
            canvas.drawText(label, labelX, baseline, labelPaint);
        }
    }

    private static final class Sector {
        final double amount;
        final int color;
        float startAngle;
        float sweepAngle;

        Sector(double amount, int color) {
            this.amount = amount;
            this.color = color;
        }
    }
}
