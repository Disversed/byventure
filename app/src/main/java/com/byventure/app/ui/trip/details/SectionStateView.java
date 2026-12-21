package com.byventure.app.ui.trip.details;

import android.content.Context;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.byventure.app.R;
import com.byventure.app.databinding.ViewSectionStateBinding;

/**
 * Единый блок состояния секции: загрузка, пустой успешный ответ («Нет информации»)
 * и отдельное состояние ошибки с кнопкой повтора.
 */
public class SectionStateView extends LinearLayout {

    private final ViewSectionStateBinding binding;

    public SectionStateView(@NonNull Context context) {
        this(context, null);
    }

    public SectionStateView(@NonNull Context context, @Nullable AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public SectionStateView(@NonNull Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        setOrientation(VERTICAL);
        setGravity(android.view.Gravity.CENTER);
        setPadding(dp(24), dp(24), dp(24), dp(24));
        binding = ViewSectionStateBinding.inflate(LayoutInflater.from(context), this);
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    public void showLoading() {
        setVisibility(VISIBLE);
        binding.progress.setVisibility(VISIBLE);
        binding.tvStateMessage.setVisibility(GONE);
        binding.btnRetry.setVisibility(GONE);
    }

    public void showEmpty() {
        setVisibility(VISIBLE);
        binding.progress.setVisibility(GONE);
        binding.tvStateMessage.setVisibility(VISIBLE);
        binding.tvStateMessage.setTextColor(
                ContextCompat.getColor(getContext(), R.color.secondary_text));
        binding.tvStateMessage.setText(R.string.trip_detail_no_info);
        binding.btnRetry.setVisibility(GONE);
    }

    public void showError(@Nullable String message, @Nullable OnClickListener retryListener) {
        setVisibility(VISIBLE);
        binding.progress.setVisibility(GONE);
        binding.tvStateMessage.setVisibility(VISIBLE);
        binding.tvStateMessage.setTextColor(ContextCompat.getColor(getContext(), R.color.error));
        String text = message;
        if (text == null || text.trim().isEmpty()) {
            text = getContext().getString(R.string.trip_detail_error);
        }
        binding.tvStateMessage.setText(text);
        if (retryListener != null) {
            binding.btnRetry.setVisibility(VISIBLE);
            binding.btnRetry.setOnClickListener(retryListener);
        } else {
            binding.btnRetry.setVisibility(GONE);
            binding.btnRetry.setOnClickListener(null);
        }
    }

    public void hide() {
        setVisibility(GONE);
    }
}
