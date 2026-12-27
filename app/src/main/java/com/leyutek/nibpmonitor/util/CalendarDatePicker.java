package com.leyutek.nibpmonitor.util;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.DatePicker;
import android.widget.TextView;

import com.leyutek.nibpmonitor.R;

import java.util.Calendar;

/**
 * Shows the app's date dialogs in calendar-grid mode instead of the
 * spinner/wheel mode. Used by report, history-filter and trend date pickers
 * so selecting a day is a single calendar tap.
 *
 * <p>A standalone XML-inflated DatePicker with datePickerMode="calendar" is
 * used instead of DatePickerDialog because the latter keeps its spinner
 * section visible on some Android versions when only setCalendarViewShown is
 * available in the public SDK.
 */
public final class CalendarDatePicker {
    private CalendarDatePicker() {
    }

    public static AlertDialog show(Activity activity, long initialDayMillis,
                                   String title,
                                   final DatePickerDialog.OnDateSetListener listener) {
        if (activity == null) throw new IllegalArgumentException("activity == null");
        if (listener == null) throw new IllegalArgumentException("listener == null");
        Calendar initial = Calendar.getInstance();
        initial.setTimeInMillis(initialDayMillis > 0L
                ? initialDayMillis : System.currentTimeMillis());
        View content = LayoutInflater.from(activity)
                .inflate(R.layout.dialog_calendar_date_picker, null, false);
        ((TextView) content.findViewById(R.id.tv_calendar_picker_title)).setText(title);
        final DatePicker picker = (DatePicker) content.findViewById(R.id.date_picker_calendar);
        picker.updateDate(initial.get(Calendar.YEAR), initial.get(Calendar.MONTH),
                initial.get(Calendar.DAY_OF_MONTH));
        final AlertDialog dialog = new AlertDialog.Builder(activity)
                .setView(content)
                .create();
        Button cancel = (Button) content.findViewById(R.id.btn_calendar_picker_cancel);
        Button ok = (Button) content.findViewById(R.id.btn_calendar_picker_ok);
        cancel.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                dialog.dismiss();
            }
        });
        ok.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                listener.onDateSet(picker, picker.getYear(), picker.getMonth(),
                        picker.getDayOfMonth());
                dialog.dismiss();
            }
        });
        dialog.show();
        return dialog;
    }
}
