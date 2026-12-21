package com.byventure.app.ui.trip.budget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.ColorInt;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.byventure.app.R;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Простая кольцевая диаграмма расходов по категориям (без сторонних библиотек).
 * Рисует доли и проценты белым текстом внутри кольца.
 */
public class BudgetDonutView extends View {

    public static final class Slice {
        public final float amount;
        @ColorInt public final int color;

        public Slice(float amount, @ColorInt int color) {
            this.amount = amount;
            this.color = color;
        }
    }

    private final Paint arcPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final List<Slice> slices = new ArrayList<>();
    private float total;
    private final int emptyColor;
    private final float density;

    public BudgetDonutView(Context context) {
        this(context, null);
    }

    public BudgetDonutView(Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public BudgetDonutView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        density = getResources().getDisplayMetrics().density;
        emptyColor = ContextCompat.getColor(context, R.color.route_timeline);

        arcPaint.setStyle(Paint.Style.STROKE);
        arcPaint.setStrokeCap(Paint.Cap.BUTT);

        textPaint.setColor(ContextCompat.getColor(context, R.color.white));
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        textPaint.setTextSize(16f * getResources().getDisplayMetrics().scaledDensity);
    }

    public void setSlices(@NonNull List<Slice> newSlices) {
        slices.clear();
        total = 0f;
        for (Slice slice : newSlices) {
            if (slice != null && slice.amount > 0f) {
                slices.add(slice);
                total += slice.amount;
            }
        }
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float width = getWidth();
        float height = getHeight();
        if (width <= 0f || height <= 0f) return;

        float size = Math.min(width, height);
        float strokeWidth = size * 0.21f;
        float radius = (size - strokeWidth) / 2f - density;
        float cx = width / 2f;
        float cy = height / 2f;
        RectF rect = new RectF(cx - radius, cy - radius, cx + radius, cy + radius);

        arcPaint.setStrokeWidth(strokeWidth);

        if (slices.isEmpty() || total <= 0f) {
            arcPaint.setColor(emptyColor);
            canvas.drawArc(rect, -90f, 360f, false, arcPaint);
            return;
        }

        float gap = slices.size() > 1 ? 1.5f : 0f;
        float startAngle = -90f;
        for (Slice slice : slices) {
            float sweep = slice.amount / total * 360f;
            float drawSweep = Math.max(0f, sweep - gap);
            arcPaint.setColor(slice.color);
            canvas.drawArc(rect, startAngle + gap / 2f, drawSweep, false, arcPaint);

            if (drawSweep >= 18f) {
                int percent = Math.round(slice.amount / total * 100f);
                float midAngle = startAngle + sweep / 2f;
                double rad = Math.toRadians(midAngle);
                float tx = cx + (float) Math.cos(rad) * radius;
                float ty = cy + (float) Math.sin(rad) * radius;
                float baseline = ty - (textPaint.descent() + textPaint.ascent()) / 2f;
                canvas.drawText(String.format(Locale.ROOT, "%d%%", percent), tx, baseline, textPaint);
            }
            startAngle += sweep;
        }
    }
}
