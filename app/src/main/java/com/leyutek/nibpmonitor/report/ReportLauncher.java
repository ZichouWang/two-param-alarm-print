package com.leyutek.nibpmonitor.report;

import android.app.Activity;
import android.app.DatePickerDialog;

import com.leyutek.nibpmonitor.util.DateRanges;
import com.leyutek.nibpmonitor.util.CalendarDatePicker;

/** Shared date-picker entry: select date -> assemble -> preview -> export/print. */
public final class ReportLauncher {
    private ReportLauncher() {
    }

    public static void chooseDateAndPreview(final Activity activity, long initialDayMillis) {
        if (activity == null) throw new IllegalArgumentException("activity == null");
        long initialDay = DateRanges.startOfDay(initialDayMillis > 0L
                ? initialDayMillis : System.currentTimeMillis());
        CalendarDatePicker.show(activity, initialDay, "选择日报日期",
                new DatePickerDialog.OnDateSetListener() {
                    @Override
                    public void onDateSet(android.widget.DatePicker view, int year,
                                          int monthOfYear, int dayOfMonth) {
                        openPreview(activity,
                                DateRanges.fromPickerDate(year, monthOfYear, dayOfMonth));
                    }
                });
    }

    public static void openPreview(Activity activity, long dayStartMillis) {
        if (activity == null) throw new IllegalArgumentException("activity == null");
        activity.startActivity(ReportPreviewActivity.createIntent(activity, dayStartMillis));
    }
}
