package com.leyutek.nibpmonitor.report;

import android.app.Activity;
import android.app.DatePickerDialog;

import com.leyutek.nibpmonitor.util.CalendarDatePicker;
import com.leyutek.nibpmonitor.util.DateRanges;

/** Opens the shared report preview for an explicit date range. */
public final class ReportLauncher {
    private ReportLauncher() {
    }

    /** Compatibility bridge for the pre-range UI; removed by the UI integration commit. */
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
        openPreview(activity, dayStartMillis, dayStartMillis);
    }

    public static void openPreview(Activity activity, long startDayMillis,
                                   long endDayMillis) {
        if (activity == null) throw new IllegalArgumentException("activity == null");
        long start = DateRanges.startOfDay(startDayMillis);
        long end = DateRanges.startOfDay(endDayMillis);
        activity.startActivity(ReportPreviewActivity.createIntent(activity, start, end));
    }
}
