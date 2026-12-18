package com.byventure.app.ui.trip.tickets;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.lifecycle.ViewModelProvider;

import com.byventure.app.R;
import com.byventure.app.data.remote.ApiCallback;
import com.byventure.app.data.remote.ApiError;
import com.byventure.app.databinding.SheetTripEntryBinding;
import com.byventure.app.ui.trip.model.TripViewModel;
import com.byventure.app.ui.trip.new_trip.NewTripViewModel;
import com.byventure.app.ui.trip.new_trip.common.FieldUi;
import com.byventure.app.ui.trip.new_trip.common.FormBottomSheet;
import com.byventure.app.ui.trip.budget.BudgetCategory;
import com.byventure.app.ui.trip.model.TripEntry;
import com.byventure.app.ui.trip.new_trip.common.TripFormats;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Попап добавления и редактирования брони/билета.
 *
 * Используется в двух сценариях:
 *  - создание нового маршрута (NewTripViewModel, изменения локальные до «Сохранить»);
 *  - текущее путешествие (TripViewModel, каждое действие сразу уходит на сервер:
 *    POST/PUT/DELETE /api/v1/travels/{travelId}/tickets).
 */
public class TripEntryBottomSheet extends FormBottomSheet {

    public static final String TAG = "TripEntryBottomSheet";
    private static final String ARG_DATE = "date";
    private static final String ARG_ENTRY_ID = "entry_id";
    private static final String ARG_CURRENT_TRIP = "current_trip";
    private static final String STATE_FROM = "from_minutes";
    private static final String STATE_TO = "to_minutes";
    private static final String STATE_CATEGORY = "category";
    private static final String STATE_TAB = "tab";

    public static TripEntryBottomSheet forNewEntry(LocalDate date) {
        return create(date, null, false);
    }

    public static TripEntryBottomSheet forEditing(TripEntry entry) {
        return create(entry.getDate(), entry.getId(), false);
    }

    public static TripEntryBottomSheet forNewCurrentEntry(LocalDate date) {
        return create(date, null, true);
    }

    public static TripEntryBottomSheet forEditingCurrent(TripEntry entry) {
        return create(entry.getDate(), entry.getId(), true);
    }

    private static TripEntryBottomSheet create(LocalDate date,
                                               @Nullable String entryId,
                                               boolean currentTrip) {
        TripEntryBottomSheet f = new TripEntryBottomSheet();
        Bundle args = new Bundle();
        args.putLong(ARG_DATE, date.toEpochDay());
        if (entryId != null) args.putString(ARG_ENTRY_ID, entryId);
        args.putBoolean(ARG_CURRENT_TRIP, currentTrip);
        f.setArguments(args);
        return f;
    }

    private SheetTripEntryBinding b;
    private NewTripViewModel newTripVm;
    private TripViewModel tripVm;
    private boolean currentTrip;
    private boolean busy;
    private LocalDate date;
    @Nullable private String entryId;
    @Nullable private TripEntry existing;
    private List<BudgetCategory> categories;

    private int initialTab;
    @Nullable private LocalTime fromTime;
    @Nullable private LocalTime toTime;
    @Nullable private BudgetCategory category;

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
        entryId = requireArguments().getString(ARG_ENTRY_ID);
        existing = entryId == null ? null
                : currentTrip ? tripVm.findEntry(entryId) : newTripVm.findEntry(entryId);

        if (savedInstanceState != null) {
            int f = savedInstanceState.getInt(STATE_FROM, -1);
            int t = savedInstanceState.getInt(STATE_TO, -1);
            int c = savedInstanceState.getInt(STATE_CATEGORY, -1);
            if (f >= 0) fromTime = LocalTime.of(f / 60, f % 60);
            if (t >= 0) toTime = LocalTime.of(t / 60, t % 60);
            if (c >= 0) category = BudgetCategory.values()[c];
            initialTab = savedInstanceState.getInt(STATE_TAB, 0);
        } else if (existing != null) {
            category = existing.getCategory();
            fromTime = existing.getFromTime();
            toTime = existing.getToTime();
            initialTab = existing.isTransport() ? 1 : 0;
        }
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putInt(STATE_FROM, fromTime == null ? -1 : fromTime.getHour() * 60 + fromTime.getMinute());
        outState.putInt(STATE_TO, toTime == null ? -1 : toTime.getHour() * 60 + toTime.getMinute());
        outState.putInt(STATE_CATEGORY, category == null ? -1 : category.ordinal());
        outState.putInt(STATE_TAB, b == null ? 0 : b.tabs.getSelectedTabPosition());
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        b = SheetTripEntryBinding.inflate(inflater, container, false);
        return b.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        // запись могли удалить, пока попап был закрыт/пересоздавался
        if (entryId != null && existing == null) {
            dismissAllowingStateLoss();
            return;
        }
        boolean editing = existing != null;
        categories = currentTrip
                ? tripVm.getSelectedCategoryList()
                : newTripVm.getSelectedCategoryList();
        if (category != null && !categories.contains(category)) category = null;

        b.tvTitle.setText(editing ? R.string.entry_title_edit : R.string.entry_title_add);
        b.btnAdd.setVisibility(editing ? View.GONE : View.VISIBLE);
        b.groupEdit.setVisibility(editing ? View.VISIBLE : View.GONE);
        b.btnClose.setOnClickListener(v -> {
            if (!busy) dismiss();
        });

        // выпадающий список категорий (первый элемент — подсказка)
        List<String> items = new ArrayList<>();
        items.add(getString(R.string.hint_category));
        for (BudgetCategory c : categories) items.add(getString(c.labelRes));
        b.spinnerCategory.setAdapter(new CategorySpinnerAdapter(requireContext(), items));
        b.spinnerCategory.setSelection(category == null ? 0 : categories.indexOf(category) + 1, false);
        b.spinnerCategory.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View v, int position, long id) {
                category = position == 0 ? null : categories.get(position - 1);
                updateButton();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        TabLayout.Tab tab = b.tabs.getTabAt(initialTab);
        if (tab != null) tab.select();
        b.tabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override public void onTabSelected(TabLayout.Tab t) { applyMode(); updateButton(); }
            @Override public void onTabUnselected(TabLayout.Tab t) {}
            @Override public void onTabReselected(TabLayout.Tab t) {}
        });

        // начальные значения при редактировании
        if (savedInstanceState == null && existing != null) {
            b.etTitle.setText(existing.getTitle());
            b.etFromAddress.setText(existing.getFromAddress());
            if (existing.getToAddress() != null) b.etToAddress.setText(existing.getToAddress());
        }

        bindText(b.etTitle, this::validateTitle, this::updateButton);
        bindText(b.etFromAddress, this::validateFromAddress, this::updateButton);
        bindText(b.etToAddress, this::validateToAddress, this::updateButton);

        b.btnFromTime.setOnClickListener(v -> pickTime(fromTime, t -> {
            fromTime = t;
            renderTimes();
            validateFromTime(true);
            validateToTime(false);
            updateButton();
        }, () -> validateFromTime(true)));

        b.btnToTime.setOnClickListener(v -> pickTime(toTime, t -> {
            toTime = t;
            renderTimes();
            validateToTime(true);
            updateButton();
        }, () -> validateToTime(true)));

        b.btnAdd.setOnClickListener(v -> {
            if (busy) return;
            TripEntry entry = buildEntry(null);
            if (!currentTrip) {
                newTripVm.addEntry(entry);
                dismiss();
                return;
            }
            setBusy(true);
            tripVm.addEntry(entry, new ApiCallback<TripEntry>() {
                @Override
                public void onSuccess(TripEntry data) {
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
            TripEntry entry = buildEntry(entryId);
            if (!currentTrip) {
                newTripVm.updateEntry(entry);
                dismiss();
                return;
            }
            setBusy(true);
            tripVm.updateEntry(entry, new ApiCallback<TripEntry>() {
                @Override
                public void onSuccess(TripEntry data) {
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

        applyMode();
        updateButton();
    }

    private TripEntry buildEntry(@Nullable String id) {
        String title = text(b.etTitle);
        String from = text(b.etFromAddress);
        return isTransport()
                ? TripEntry.transportTicket(id, date, title, category, from, fromTime,
                text(b.etToAddress), toTime)
                : TripEntry.booking(id, date, title, category, from, fromTime);
    }

    private void confirmDelete() {
        if (busy) return;
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.delete_title)
                .setMessage(R.string.delete_message)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.action_delete, (d, w) -> {
                    if (!currentTrip) {
                        newTripVm.removeEntry(entryId);
                        dismiss();
                        return;
                    }
                    setBusy(true);
                    tripVm.removeEntry(entryId, new ApiCallback<Void>() {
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

    private boolean isTransport() {
        return b.tabs.getSelectedTabPosition() == 1;
    }

    private void applyMode() {
        boolean t = isTransport();
        b.tilFromAddress.setHint(getString(t ? R.string.hint_from : R.string.hint_address));
        b.groupTo.setVisibility(t ? View.VISIBLE : View.GONE);
        if (!t) {
            b.tilToAddress.setError(null);
            FieldUi.setError(b.btnToTime, b.tvToTimeError, null);
        }
        renderTimes();
    }

    private void renderTimes() {
        boolean t = isTransport();
        FieldUi.setPickerValue(b.btnFromTime,
                fromTime == null ? null : fromTime.format(TripFormats.TIME),
                getString(t ? R.string.time_departure : R.string.time_booking));
        FieldUi.setPickerValue(b.btnToTime,
                toTime == null ? null : toTime.format(TripFormats.TIME),
                getString(R.string.time_arrival));
    }

    private boolean validateTitle(boolean show) {
        String t = text(b.etTitle);
        String e = t.isEmpty() ? getString(R.string.error_title_empty)
                : t.length() > NewTripViewModel.MAX_TITLE_LENGTH
                ? getString(R.string.error_title_long, NewTripViewModel.MAX_TITLE_LENGTH) : null;
        return check(b.tilTitle, e, show);
    }

    private boolean validateAddress(TextInputLayout til, TextInputEditText et, boolean show) {
        String t = text(et);
        String e = t.isEmpty() ? getString(R.string.error_address_empty)
                : t.length() > NewTripViewModel.MAX_ADDRESS_LENGTH
                ? getString(R.string.error_address_long, NewTripViewModel.MAX_ADDRESS_LENGTH) : null;
        return check(til, e, show);
    }

    private boolean validateFromAddress(boolean show) {
        return validateAddress(b.tilFromAddress, b.etFromAddress, show);
    }

    private boolean validateToAddress(boolean show) {
        return !isTransport() || validateAddress(b.tilToAddress, b.etToAddress, show);
    }

    private boolean validateFromTime(boolean show) {
        if (fromTime != null) {
            FieldUi.setError(b.btnFromTime, b.tvFromTimeError, null);
            return true;
        }
        if (show) FieldUi.setError(b.btnFromTime, b.tvFromTimeError, getString(R.string.error_time_empty));
        return false;
    }

    private boolean validateToTime(boolean show) {
        if (!isTransport()) return true;
        if (toTime == null) {
            if (show) FieldUi.setError(b.btnToTime, b.tvToTimeError, getString(R.string.error_time_empty));
            return false;
        }
        if (fromTime != null && !toTime.isAfter(fromTime)) {
            FieldUi.setError(b.btnToTime, b.tvToTimeError, getString(R.string.error_arrival_before_departure));
            return false;
        }
        FieldUi.setError(b.btnToTime, b.tvToTimeError, null);
        return true;
    }

    private void updateButton() {
        // '&' намеренно: все валидаторы должны отработать
        boolean ok = validateTitle(false) & (category != null)
                & validateFromAddress(false) & validateFromTime(false)
                & validateToAddress(false) & validateToTime(false) & !busy;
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