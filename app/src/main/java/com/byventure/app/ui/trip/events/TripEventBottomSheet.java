package com.byventure.app.ui.trip.events;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.byventure.app.R;
import com.byventure.app.data.remote.ApiCallback;
import com.byventure.app.data.remote.ApiError;
import com.byventure.app.databinding.SheetTripEventBinding;
import com.byventure.app.ui.trip.model.TripEvent;
import com.byventure.app.ui.trip.model.TripViewModel;
import com.byventure.app.ui.trip.new_trip.NewTripViewModel;
import com.byventure.app.ui.trip.new_trip.common.FieldUi;
import com.byventure.app.ui.trip.new_trip.common.FormBottomSheet;
import com.byventure.app.ui.trip.new_trip.common.TripFormats;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * Попап добавления и редактирования события.
 *
 * Используется в двух сценариях:
 *  - создание нового маршрута (NewTripViewModel, изменения локальные до «Сохранить»);
 *  - текущее путешествие (TripViewModel, каждое действие сразу уходит на сервер:
 *    POST/PUT/DELETE /api/v1/travels/{travelId}/events).
 */
public class TripEventBottomSheet extends FormBottomSheet {

    public static final String TAG = "TripEventBottomSheet";
    private static final String ARG_DATE = "date";
    private static final String ARG_EVENT_ID = "event_id";
    private static final String ARG_CURRENT_TRIP = "current_trip";
    private static final String STATE_TIME = "time_minutes";

    public static TripEventBottomSheet forNewEvent(LocalDate date) {
        return create(date, null, false);
    }

    public static TripEventBottomSheet forEditing(TripEvent event) {
        return create(event.getDate(), event.getId(), false);
    }

    public static TripEventBottomSheet forNewCurrentEvent(LocalDate date) {
        return create(date, null, true);
    }

    public static TripEventBottomSheet forEditingCurrent(TripEvent event) {
        return create(event.getDate(), event.getId(), true);
    }

    private static TripEventBottomSheet create(LocalDate date,
                                               @Nullable String eventId,
                                               boolean currentTrip) {
        TripEventBottomSheet f = new TripEventBottomSheet();
        Bundle args = new Bundle();
        args.putLong(ARG_DATE, date.toEpochDay());
        if (eventId != null) args.putString(ARG_EVENT_ID, eventId);
        args.putBoolean(ARG_CURRENT_TRIP, currentTrip);
        f.setArguments(args);
        return f;
    }

    private SheetTripEventBinding b;
    private NewTripViewModel newTripVm;
    private TripViewModel tripVm;
    private boolean currentTrip;
    private LocalDate date;
    @Nullable private String eventId;
    @Nullable private TripEvent existing;
    @Nullable private LocalTime time;
    private boolean busy;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        currentTrip = requireArguments().getBoolean(ARG_CURRENT_TRIP, false);
        if (currentTrip) {
            tripVm = new ViewModelProvider(requireActivity()).get(TripViewModel.class);
        } else {
            newTripVm = new ViewModelProvider(requireActivity()).get(NewTripViewModel.class);
        }
        date = LocalDate.ofEpochDay(requireArguments().getLong(ARG_DATE));
        eventId = requireArguments().getString(ARG_EVENT_ID);
        existing = eventId == null ? null
                : currentTrip ? tripVm.findEvent(eventId) : newTripVm.findEvent(eventId);

        if (savedInstanceState != null) {
            int t = savedInstanceState.getInt(STATE_TIME, -1);
            if (t >= 0) time = LocalTime.of(t / 60, t % 60);
        } else if (existing != null) {
            time = existing.getTime();
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_TIME, time == null ? -1 : time.getHour() * 60 + time.getMinute());
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        b = SheetTripEventBinding.inflate(inflater, container, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        // событие могли удалить, пока попап пересоздавался
        if (eventId != null && existing == null) {
            dismissAllowingStateLoss();
            return;
        }
        boolean editing = existing != null;

        b.tvTitle.setText(editing ? R.string.entry_title_edit : R.string.entry_title_add);
        b.btnAdd.setVisibility(editing ? View.GONE : View.VISIBLE);
        b.groupEdit.setVisibility(editing ? View.VISIBLE : View.GONE);
        b.btnClose.setOnClickListener(v -> {
            if (!busy) dismiss();
        });

        if (savedInstanceState == null && existing != null) {
            b.etTitle.setText(existing.getTitle());
            b.etAddress.setText(existing.getAddress());
        }

        bindText(b.etTitle, this::validateTitle, this::updateButton);
        bindText(b.etAddress, this::validateAddress, this::updateButton);

        b.btnTime.setOnClickListener(v -> pickTime(time, t -> {
            time = t;
            renderTime();
            validateTime(true);
            updateButton();
        }, () -> validateTime(true)));

        b.btnAdd.setOnClickListener(v -> {
            if (busy) return;
            TripEvent event = buildEvent(null);
            if (!currentTrip) {
                newTripVm.addEvent(event);
                dismiss();
                return;
            }
            setBusy(true);
            tripVm.addEvent(event, new ApiCallback<TripEvent>() {
                @Override
                public void onSuccess(TripEvent data) {
                    if (b == null) return;
                    dismiss();
                }

                @Override
                public void onError(ApiError error) {
                    if (b == null) return;
                    setBusy(false);
                    showError(error);
                }
            });
        });
        b.btnSave.setOnClickListener(v -> {
            if (busy) return;
            TripEvent event = buildEvent(eventId);
            if (!currentTrip) {
                newTripVm.updateEvent(event);
                dismiss();
                return;
            }
            setBusy(true);
            tripVm.updateEvent(event, new ApiCallback<TripEvent>() {
                @Override
                public void onSuccess(TripEvent data) {
                    if (b == null) return;
                    dismiss();
                }

                @Override
                public void onError(ApiError error) {
                    if (b == null) return;
                    setBusy(false);
                    showError(error);
                }
            });
        });
        b.btnDelete.setOnClickListener(v -> confirmDelete());

        renderTime();
        updateButton();
    }

    private TripEvent buildEvent(@Nullable String id) {
        return TripEvent.create(id, date, text(b.etTitle), text(b.etAddress), time);
    }

    private void confirmDelete() {
        if (busy) return;
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.delete_title)
                .setMessage(R.string.delete_message)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.action_delete, (d, w) -> {
                    if (!currentTrip) {
                        newTripVm.removeEvent(eventId);
                        dismiss();
                        return;
                    }
                    setBusy(true);
                    tripVm.removeEvent(eventId, new ApiCallback<Void>() {
                        @Override
                        public void onSuccess(Void data) {
                            if (b == null) return;
                            dismiss();
                        }

                        @Override
                        public void onError(ApiError error) {
                            if (b == null) return;
                            setBusy(false);
                            showError(error);
                        }
                    });
                })
                .show();
    }

    private void setBusy(boolean value) {
        busy = value;
        if (b != null) b.btnClose.setEnabled(!value);
        updateButton();
    }

    private void showError(ApiError error) {
        String message;
        if (error.isNetworkError()) {
            message = getString(R.string.auth_error_network);
        } else if (!error.getFieldErrors().isEmpty()) {
            message = error.getFieldErrors().values().iterator().next();
        } else {
            message = error.getMessage().isEmpty()
                    ? getString(R.string.auth_error_server)
                    : error.getMessage();
        }
        Toast.makeText(requireContext(), message, Toast.LENGTH_LONG).show();
    }

    private void renderTime() {
        FieldUi.setPickerValue(b.btnTime,
                time == null ? null : time.format(TripFormats.TIME),
                getString(R.string.time_event));
    }

    // ---------- валидация ----------

    private boolean validateTitle(boolean show) {
        String t = text(b.etTitle);
        String e = t.isEmpty() ? getString(R.string.error_title_empty)
                : t.length() > NewTripViewModel.MAX_TITLE_LENGTH
                ? getString(R.string.error_title_long, NewTripViewModel.MAX_TITLE_LENGTH) : null;
        return check(b.tilTitle, e, show);
    }

    private boolean validateAddress(boolean show) {
        String t = text(b.etAddress);
        String e = t.isEmpty() ? getString(R.string.error_address_empty)
                : t.length() > NewTripViewModel.MAX_ADDRESS_LENGTH
                ? getString(R.string.error_address_long, NewTripViewModel.MAX_ADDRESS_LENGTH) : null;
        return check(b.tilAddress, e, show);
    }

    private boolean validateTime(boolean show) {
        if (time != null) {
            FieldUi.setError(b.btnTime, b.tvTimeError, null);
            return true;
        }
        if (show) FieldUi.setError(b.btnTime, b.tvTimeError, getString(R.string.error_time_empty));
        return false;
    }

    private void updateButton() {
        // '&' намеренно: все валидаторы должны отработать
        boolean ok = validateTitle(false) & validateAddress(false) & validateTime(false) & !busy;
        b.btnAdd.setEnabled(ok);
        b.btnSave.setEnabled(ok);
        b.btnDelete.setEnabled(!busy);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        b = null;
    }
}
